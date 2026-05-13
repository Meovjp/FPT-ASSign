package com.devteria.profile.controller;

import com.devteria.profile.dto.ApiResponse;
import com.devteria.profile.dto.request.AdminDecisionRequest;
import com.devteria.profile.dto.response.ProcessStatusResponse;
import com.devteria.profile.dto.response.TaskResponse;
import com.devteria.profile.entity.User;
import com.devteria.profile.service.CamundaWorkflowService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

/**
 * WorkflowController - Camunda BPMN Task APIs
 *
 * ─── ADMIN APIs ──────────────────────────────────────────────────────────
 * GET  /workflow/tasks/admin                  → List tất cả tasks đang chờ admin
 * POST /workflow/tasks/{taskId}/claim         → Admin claim task về mình
 * POST /workflow/tasks/{taskId}/approve       → Admin approve hồ sơ (kèm interestRate)
 * POST /workflow/tasks/{taskId}/reject        → Admin reject hồ sơ (kèm lý do)
 *
 * ─── BORROWER APIs ───────────────────────────────────────────────────────
 * GET  /workflow/tasks/borrower               → Borrower xem tasks cần update
 * POST /workflow/tasks/{taskId}/resubmit      → Borrower resubmit sau khi cập nhật profile
 *
 * ─── COMMON APIs ─────────────────────────────────────────────────────────
 * GET  /workflow/process/{processInstanceId}  → Xem trạng thái 1 process
 */
@RestController
@RequestMapping("/workflow")
@RequiredArgsConstructor
public class WorkflowController {

    private final CamundaWorkflowService camundaWorkflowService;

    // ─── ADMIN: Query Tasks ──────────────────────────────────────────────────

    /**
     * Admin xem tất cả tasks đang chờ xét duyệt.
     * CandidateGroup = "ROLE_ADMIN", TaskKey = "task_adminReview"
     */
    @GetMapping("/tasks/admin")
    @PreAuthorize("hasRole('ADMIN')") // Phân quyền Admin
    public ApiResponse<List<TaskResponse>> getAdminTasks() {
        return ApiResponse.<List<TaskResponse>>builder()
                .result(camundaWorkflowService.getAdminPendingTasks())
                .build();
    }
    /**
     * Admin xem tất cả tasks bản thân đã claim

     */
    @GetMapping("/tasks/assigned")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<List<TaskResponse>> getAssignedTasks(
            @AuthenticationPrincipal Jwt jwt) {

        String username = jwt.getClaimAsString("preferred_username");

        return ApiResponse.<List<TaskResponse>>builder()
                .result(camundaWorkflowService.getAssignedTasks(username))
                .build();
    }

    /**
     * Admin claim task về mình trước khi xử lý.
     * Sau khi claim, task sẽ được assign cho admin đó.
     */
    @PostMapping("/tasks/{taskId}/claim")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<String> claimTask(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String taskId
            ) {
        String username = jwt.getClaimAsString("preferred_username");

        camundaWorkflowService.claimTask(taskId, username);

        return ApiResponse.<String>builder()
                .message("Task " + taskId + " claimed by " + username)
                .build();
    }

    /**
     * Admin APPROVE hồ sơ.
     *
     * Request body:
     * {
     *   "interestRate": 12.5
     * }
     *
     * Triggers: NotifyApprovalDelegate → end event (profile APPROVED)
     */
    @PostMapping("/tasks/{taskId}/approve")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<String> approveProfile(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String taskId,
            @RequestBody AdminDecisionRequest request
           ) {
        String username = jwt.getClaimAsString("preferred_username");

        camundaWorkflowService.approveProfile(taskId, request, username);

        return ApiResponse.<String>builder()
                .message("Profile approved with interest rate " + request.getInterestRate() + "% by " + username)
                .build();
    }

    /**
     * Admin REJECT hồ sơ.
     *
     * Request body:
     * {
     *   "rejectionReason": "Thu nhập không đủ điều kiện"
     * }
     *
     * Triggers: NotifyRejectionDelegate → task_borrowerUpdate (borrower cần update lại)
     */
    @PostMapping("/tasks/{taskId}/reject")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<String> rejectProfile( @AuthenticationPrincipal Jwt jwt,
            @PathVariable String taskId,
            @RequestBody AdminDecisionRequest request) {
        String username = jwt.getClaimAsString("preferred_username");

        camundaWorkflowService.rejectProfile(taskId, request, username);

        return ApiResponse.<String>builder()
                .message("Profile rejected by " + username + ". Reason: " + request.getRejectionReason())
                .build();
    }

    // ─── BORROWER: Tasks ─────────────────────────────────────────────────────

    /**
     * Borrower xem danh sách tasks cần thực hiện (sau khi bị reject).
     * TaskKey = "task_borrowerUpdate", assignee = borrowerUsername
     */
    @GetMapping("/tasks/borrower")
    @PreAuthorize("hasRole('BORROWER')") // Phân quyền Borrower
    public ApiResponse<List<TaskResponse>> getBorrowerTasks( @AuthenticationPrincipal Jwt jwt) {
        String username = jwt.getClaimAsString("preferred_username");

        return ApiResponse.<List<TaskResponse>>builder()
                .result(camundaWorkflowService.getBorrowerPendingTasks(username))
                .build();
    }

    /**
     * Borrower resubmit sau khi đã cập nhật profile.
     *
     * Flow:
     * 1. Borrower gọi PUT /borrower/profile để cập nhật thông tin
     * 2. Borrower gọi POST /workflow/tasks/{taskId}/resubmit
     * 3. Camunda engine → CalculateRiskScore → AdminReview (vòng lặp)
     */
    @PostMapping("/tasks/{taskId}/resubmit")
    @PreAuthorize("hasRole('BORROWER')")
    public ApiResponse<String> resubmitProfile( @AuthenticationPrincipal Jwt jwt,
            @PathVariable String taskId) {
        String username = jwt.getClaimAsString("preferred_username");


        camundaWorkflowService.borrowerResubmit(taskId, username);

        return ApiResponse.<String>builder()
                .message("Profile resubmitted for review. The system will recalculate your risk score.")
                .build();
    }

    // ─── Common ──────────────────────────────────────────────────────────────

    /**
     * Xem trạng thái của một process instance cụ thể.
     * Có thể dùng bởi admin hoặc borrower.
     */
    @GetMapping("/process/{processInstanceId}")
    public ApiResponse<ProcessStatusResponse> getProcessStatus(
            @PathVariable String processInstanceId) {

        return ApiResponse.<ProcessStatusResponse>builder()
                .result(camundaWorkflowService.getProcessStatus(processInstanceId))
                .build();
    }
}