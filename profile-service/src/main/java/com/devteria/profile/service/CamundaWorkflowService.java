package com.devteria.profile.service;

import com.devteria.profile.dto.request.AdminDecisionRequest;
import com.devteria.profile.dto.response.ProcessStatusResponse;
import com.devteria.profile.dto.response.TaskResponse;
import com.devteria.profile.entity.BorrowerProfile;
import com.devteria.profile.exception.AppException;
import com.devteria.profile.exception.ErrorCode;
import com.devteria.profile.notification.kafka.WorkflowNotificationProducer;
import com.devteria.profile.repository.BorrowerProfileRepository;
import com.devteria.profile.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.camunda.bpm.engine.HistoryService;
import org.camunda.bpm.engine.RuntimeService;
import org.camunda.bpm.engine.TaskService;
import org.camunda.bpm.engine.runtime.ProcessInstance;
import org.camunda.bpm.engine.task.Task;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * CamundaWorkflowService
 *
 * Chịu trách nhiệm tương tác với Camunda Engine:
 * - start process
 * - query tasks
 * - complete tasks (approve/reject/resubmit)
 * - query process status
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class CamundaWorkflowService {

    private static final String PROCESS_DEFINITION_KEY = "borrower-approval-process";

    private final RuntimeService runtimeService;
    private final TaskService taskService;
    private final HistoryService historyService;
    private final BorrowerProfileService borrowerProfileService;
    private final BorrowerProfileRepository borrowerProfileRepository;
    private final WorkflowNotificationProducer workflowNotificationProducer;
    // BỔ SUNG ĐỂ LẤY THÔNG TIN USER (CHO FAT EVENT)
    private final UserRepository userRepository;
    // ─── START PROCESS ──────────────────────────────────────────────────────

    /**
     * Start borrower-approval-process khi borrower submit hồ sơ.
     *
     * @param borrowerUserId ID của borrower
     * @param borrowerUsername username của borrower (dùng cho UserTask assignee)
     * @return processInstanceId
     */
    @Transactional
    public String startApprovalProcess(String borrowerUserId, String borrowerUsername) {
        // Kiểm tra profile tồn tại
        BorrowerProfile profile = borrowerProfileService.getProfileByUserId(borrowerUserId);

        // Nếu process cũ đang chạy → không start thêm
        if (profile.getProcessInstanceId() != null) {
            boolean isRunning = runtimeService.createProcessInstanceQuery()
                    .processInstanceId(profile.getProcessInstanceId())
                    .count() > 0;
            if (isRunning) {
                throw new AppException(ErrorCode.PROCESS_ALREADY_RUNNING);
            }
        }

        // Build process variables
        Map<String, Object> variables = new HashMap<>();
        variables.put("borrowerUserId", borrowerUserId);
        variables.put("borrowerUsername", borrowerUsername);
        variables.put("approved", false);
        variables.put("interestRate", 0.0);
        variables.put("rejectionReason", "");
        variables.put("riskScore", 0);
        variables.put("riskCategory", "");
        variables.put("rejectionCount", profile.getRejectionCount() != null ? profile.getRejectionCount() : 0);

        // Start process
        ProcessInstance instance = runtimeService.startProcessInstanceByKey(
                PROCESS_DEFINITION_KEY,
                "borrower-" + borrowerUserId,   // business key
                variables
        );

        String processInstanceId = instance.getProcessInstanceId();
        log.info("[Camunda] Process started: processInstanceId={}, borrowerUserId={}",
                processInstanceId, borrowerUserId);

        // Mark profile as UNDER_REVIEW
        borrowerProfileService.markAsUnderReview(borrowerUserId, processInstanceId);

        // Noti kafka
        workflowNotificationProducer.publishProfileSubmitted(borrowerUsername, processInstanceId);

        return processInstanceId;
    }

    // ─── ADMIN TASKS ────────────────────────────────────────────────────────

    /**
     * Lấy danh sách tất cả task đang chờ admin xử lý.
     * TaskDefinitionKey = "task_adminReview", candidateGroup = "admin"
     */
    public List<TaskResponse> getAdminPendingTasks() {
        List<Task> tasks = taskService.createTaskQuery()
                .taskDefinitionKey("task_adminReview")
                .taskCandidateGroup("ROLE_ADMIN")
                .orderByTaskCreateTime().desc()
                .list();

        return tasks.stream().map(this::toTaskResponse).toList();
    }

    /**
     * Admin claim task (nhận task về mình trước khi xử lý).
     */
    public void claimTask(String taskId, String adminUsername) {
        Task task = getTaskOrThrow(taskId);
        taskService.claim(task.getId(), adminUsername);
        // Noti kafka
        String borrowerUsername = resolveBorrowerUsername(task);
        workflowNotificationProducer.publishTaskClaimed(
                adminUsername,
                borrowerUsername,
                taskId,
                task.getProcessInstanceId()
        );
        log.info("[Camunda] Task {} claimed by admin={}", taskId, adminUsername);
    }

    /**
     * Admin duyệt hồ sơ (APPROVED).
     *
     * Complete task_adminReview với approved=true, interestRate=<giá trị admin nhập>.
     */
    @Transactional
    public void approveProfile(String taskId, AdminDecisionRequest request, String adminUsername) {
        Task task = getTaskOrThrow(taskId);

        if (request.getInterestRate() == null || request.getInterestRate() <= 0) {
            throw new AppException(ErrorCode.INVALID_INTEREST_RATE);
        }

        Map<String, Object> variables = new HashMap<>();
        variables.put("approved", true);
        variables.put("interestRate", request.getInterestRate());
        variables.put("rejectionReason", "");

        taskService.complete(task.getId(), variables);

        // Noti kafka
        String borrowerUsername = resolveBorrowerUsername(task);
        workflowNotificationProducer.publishTaskApproved(
                adminUsername,
                borrowerUsername,
                taskId,
                task.getProcessInstanceId(),
                request.getInterestRate()
        );

        log.info("[Camunda] Task {} completed (APPROVED) by admin, interestRate={}", taskId, request.getInterestRate());
    }

    /**
     * Admin từ chối hồ sơ (REJECTED).
     *
     * Complete task_adminReview với approved=false, rejectionReason=<lý do>.
     */
    @Transactional
    public void rejectProfile(String taskId, AdminDecisionRequest request, String adminUsername) {
        Task task = getTaskOrThrow(taskId);

        if (request.getRejectionReason() == null || request.getRejectionReason().isBlank()) {
            throw new AppException(ErrorCode.REJECTION_REASON_REQUIRED);
        }

        Map<String, Object> variables = new HashMap<>();
        variables.put("approved", false);
        variables.put("rejectionReason", request.getRejectionReason());
        variables.put("interestRate", 0.0);

        taskService.complete(task.getId(), variables);

        // Noti kafka
        String borrowerUsername = resolveBorrowerUsername(task);
        workflowNotificationProducer.publishTaskRejected(
                adminUsername,
                borrowerUsername,
                taskId,
                task.getProcessInstanceId(),
                request.getRejectionReason()
        );

        log.info("[Camunda] Task {} completed (REJECTED) by admin, reason={}", taskId, request.getRejectionReason());
    }

    // ─── BORROWER TASKS ─────────────────────────────────────────────────────

    /**
     * Lấy task borrower cần xử lý sau khi bị từ chối.
     * TaskDefinitionKey = "task_borrowerUpdate", assignee = borrowerUsername
     */
    public List<TaskResponse> getBorrowerPendingTasks(String borrowerUsername) {
        List<Task> tasks = taskService.createTaskQuery()
                .taskDefinitionKey("task_borrowerUpdate")
                .taskAssignee(borrowerUsername)
                .orderByTaskCreateTime().desc()
                .list();

        return tasks.stream().map(this::toTaskResponse).toList();
    }

    /**
     * Borrower complete task update profile (sau khi đã cập nhật profile qua API riêng).
     *
     * Complete task_borrowerUpdate → flow quay về CalculateRiskScore.
     */
    @Transactional
    public void borrowerResubmit(String taskId, String borrowerUsername) {
        Task task = getTaskOrThrow(taskId);

        // Verify ownership
        if (!borrowerUsername.equals(task.getAssignee())) {
            throw new AppException(ErrorCode.UNAUTHORIZED);
        }

        Map<String, Object> variables = new HashMap<>();
        variables.put("profileUpdated", true);

        // Reset rejection variables cho vòng xét duyệt mới
        variables.put("approved", false);
        variables.put("rejectionReason", "");

        taskService.complete(task.getId(), variables);



        // Update profile status back to UNDER_REVIEW
        String borrowerUserId = (String) runtimeService.getVariable(
                task.getProcessInstanceId(), "borrowerUserId");
        if (borrowerUserId != null) {
            borrowerProfileRepository.findByUserId(borrowerUserId).ifPresent(profile -> {
                profile.setStatus(com.devteria.profile.entity.ApprovalStatus.UNDER_REVIEW);
                borrowerProfileRepository.save(profile);
            });
        }
        workflowNotificationProducer.publishProfileResubmitted(borrowerUsername, task.getProcessInstanceId());
        log.info("[Camunda] Borrower {} resubmitted profile via task {}", borrowerUsername, taskId);

    }

    // ─── PROCESS STATUS ─────────────────────────────────────────────────────

    /**
     * Lấy trạng thái hiện tại của một process instance.
     */
    public ProcessStatusResponse getProcessStatus(String processInstanceId) {
        // Kiểm tra process còn đang chạy không
        ProcessInstance instance = runtimeService.createProcessInstanceQuery()
                .processInstanceId(processInstanceId)
                .singleResult();

        if (instance != null) {
            // Process đang chạy → lấy task hiện tại
            List<Task> currentTasks = taskService.createTaskQuery()
                    .processInstanceId(processInstanceId)
                    .list();

            String currentTaskName = currentTasks.isEmpty()
                    ? "Processing..."
                    : currentTasks.get(0).getName();

            String borrowerUserId = (String) runtimeService.getVariable(processInstanceId, "borrowerUserId");
            String riskCategory = (String) runtimeService.getVariable(processInstanceId, "riskCategory");
            Integer riskScore = (Integer) runtimeService.getVariable(processInstanceId, "riskScore");

            return ProcessStatusResponse.builder()
                    .processInstanceId(processInstanceId)
                    .status("RUNNING")
                    .currentTask(currentTaskName)
                    .borrowerUserId(borrowerUserId)
                    .riskScore(riskScore)
                    .riskCategory(riskCategory)
                    .build();
        }

        // Process đã kết thúc → check history
        var historicInstance = historyService.createHistoricProcessInstanceQuery()
                .processInstanceId(processInstanceId)
                .singleResult();

        if (historicInstance != null) {
            BorrowerProfile profile = borrowerProfileRepository
                    .findByProcessInstanceId(processInstanceId)
                    .orElse(null);

            return ProcessStatusResponse.builder()
                    .processInstanceId(processInstanceId)
                    .status("COMPLETED")
                    .currentTask("Ended")
                    .riskScore(profile != null ? profile.getRiskScore() : null)
                    .riskCategory(profile != null ? profile.getRiskCategory() : null)
                    .interestRate(profile != null ? profile.getInterestRate() : null)
                    .build();
        }

        throw new AppException(ErrorCode.PROCESS_NOT_FOUND);
    }

    // ─── Helpers ────────────────────────────────────────────────────────────

    private Task getTaskOrThrow(String taskId) {
        Task task = taskService.createTaskQuery()
                .taskId(taskId)
                .singleResult();
        if (task == null) {
            throw new AppException(ErrorCode.TASK_NOT_FOUND);
        }
        return task;
    }

    private TaskResponse toTaskResponse(Task task) {
        String processInstanceId = task.getProcessInstanceId();
        String borrowerUserId = null;
        String riskCategory = null;
        Integer riskScore = null;

        try {
            borrowerUserId = (String) runtimeService.getVariable(processInstanceId, "borrowerUserId");
            riskCategory = (String) runtimeService.getVariable(processInstanceId, "riskCategory");
            riskScore = (Integer) runtimeService.getVariable(processInstanceId, "riskScore");
        } catch (Exception ignored) {}

        return TaskResponse.builder()
                .taskId(task.getId())
                .taskName(task.getName())
                .taskDefinitionKey(task.getTaskDefinitionKey())
                .processInstanceId(processInstanceId)
                .assignee(task.getAssignee())
                .createTime(task.getCreateTime())
                .borrowerUserId(borrowerUserId)
                .riskScore(riskScore)
                .riskCategory(riskCategory)
                .build();
    }

    @Transactional(readOnly = true)
    public List<TaskResponse> getAssignedTasks(String adminUsername) {
        List<Task> tasks = taskService.createTaskQuery()
                .taskDefinitionKey("task_adminReview")
                .taskAssignee(adminUsername)
                .orderByTaskCreateTime().desc()
                .list();

        return tasks.stream()
                .map(this::toTaskResponse)
                .toList();
    }
    private String resolveBorrowerUsername(Task task) {
        Object value = runtimeService.getVariable(task.getProcessInstanceId(), "borrowerUsername");
        return value != null ? value.toString() : null;
    }
}