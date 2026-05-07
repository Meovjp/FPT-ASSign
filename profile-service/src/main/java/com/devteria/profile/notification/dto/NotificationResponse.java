package com.devteria.profile.notification.dto;

import java.time.LocalDateTime;
import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotificationResponse {
    private UUID id;
    private String eventType;
    private String recipientUsername;
    private String actorUsername;
    private String title;
    private String content;
    private String processInstanceId;
    private String taskId;
    private boolean readStatus;
    private LocalDateTime createdAt;
    private LocalDateTime readAt;
}