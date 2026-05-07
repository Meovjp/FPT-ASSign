package com.devteria.profile.notification.kafka;

import com.devteria.profile.notification.dto.WorkflowNotificationEvent;
import com.devteria.profile.notification.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class WorkflowNotificationConsumer {

    private final NotificationService notificationService;

    // Cấu hình concurrency = "3" để Spring tạo ra 3 Threads.
    // Mỗi Thread sẽ gắn (assign) độc quyền với 1 Partition.
    @KafkaListener(
            topics = "${app.kafka.topics.workflow-notifications:workflow.notifications}",
            groupId = "profile-service-notification",
            concurrency = "3"
    )
    public void consume(WorkflowNotificationEvent event) {
        notificationService.handleEvent(event);
    }
}