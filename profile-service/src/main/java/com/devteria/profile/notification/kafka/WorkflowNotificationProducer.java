package com.devteria.profile.notification.kafka;

import com.devteria.profile.notification.dto.WorkflowNotificationEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class WorkflowNotificationProducer {

    private final KafkaTemplate<String, WorkflowNotificationEvent> kafkaTemplate;



    @Value("${app.kafka.topics.workflow-notifications:workflow.notifications}")
    private String workflowNotificationsTopic;

    public void publishProfileSubmitted(String borrowerUsername, String processInstanceId) {
        publish(WorkflowNotificationEvent.builder()
                .eventId(UUID.randomUUID().toString())
                .eventType("PROFILE_SUBMITTED")
                .recipientRole("ROLE_ADMIN")
                .actorUsername(borrowerUsername)
                .title("Có hồ sơ mới cần duyệt")
                .content("Borrower " + borrowerUsername + " vừa submit hồ sơ.")
                .processInstanceId(processInstanceId)
                .occurredAt(Instant.now())
                .metadata(Map.of("actor", borrowerUsername))
                .build());
    }

    public void publishTaskClaimed(String adminUsername, String borrowerUsername, String taskId, String processInstanceId) {
        publish(WorkflowNotificationEvent.builder()
                .eventId(UUID.randomUUID().toString())
                .eventType("TASK_CLAIMED")
                .recipientUsernames(List.of(adminUsername, borrowerUsername))
                .actorUsername(adminUsername)
                .title("Task đã được claim")
                .content("Admin " + adminUsername + " đã claim task của hồ sơ " + borrowerUsername + ".")
                .processInstanceId(processInstanceId)
                .taskId(taskId)
                .occurredAt(Instant.now())
                .metadata(Map.of("adminUsername", adminUsername, "borrowerUsername", borrowerUsername))
                .build());
    }

    public void publishTaskApproved(String adminUsername, String borrowerUsername, String taskId, String processInstanceId, Double interestRate) {
        publish(WorkflowNotificationEvent.builder()
                .eventId(UUID.randomUUID().toString())
                .eventType("TASK_APPROVED")
                .recipientUsernames(List.of(borrowerUsername))
                .actorUsername(adminUsername)
                .title("Hồ sơ đã được phê duyệt")
                .content("Hồ sơ của bạn đã được duyệt với lãi suất " + interestRate + "%.")
                .processInstanceId(processInstanceId)
                .taskId(taskId)
                .occurredAt(Instant.now())
                .metadata(Map.of("interestRate", interestRate))
                .build());
    }

    public void publishTaskRejected(String adminUsername, String borrowerUsername, String taskId, String processInstanceId, String reason) {
        publish(WorkflowNotificationEvent.builder()
                .eventId(UUID.randomUUID().toString())
                .eventType("TASK_REJECTED")
                .recipientUsernames(List.of(borrowerUsername))
                .actorUsername(adminUsername)
                .title("Hồ sơ bị từ chối")
                .content("Hồ sơ của bạn bị từ chối. Lý do: " + reason)
                .processInstanceId(processInstanceId)
                .taskId(taskId)
                .occurredAt(Instant.now())
                .metadata(Map.of("reason", reason))
                .build());
    }

    public void publishProfileResubmitted(String borrowerUsername, String processInstanceId) {
        publish(WorkflowNotificationEvent.builder()
                .eventId(UUID.randomUUID().toString())
                .eventType("PROFILE_RESUBMITTED")
                .recipientRole("ROLE_ADMIN")
                .actorUsername(borrowerUsername)
                .title("Hồ sơ đã được nộp lại")
                .content("Borrower " + borrowerUsername + " vừa cập nhật và nộp lại hồ sơ.")
                .processInstanceId(processInstanceId)
                .occurredAt(Instant.now())
                .metadata(Map.of("borrowerUsername", borrowerUsername))
                .build());
    }

    private void publish(WorkflowNotificationEvent event) {
        // Ưu tiên dùng processInstanceId làm Key. Nếu không có thì mới fallback về eventId.
        String partitionKey = event.getProcessInstanceId() != null
                ? event.getProcessInstanceId()
                : event.getEventId();
        kafkaTemplate.send(workflowNotificationsTopic, partitionKey, event);
    }
}