package com.devteria.profile.notification.dto;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WorkflowNotificationEvent {

    private String eventId;
    private String eventType;
    private List<String> recipientUsernames;
    private String recipientRole;
    private String actorUsername;
    private String title;
    private String content;
    private String processInstanceId;
    private String taskId;
    private Instant occurredAt;
    private Map<String, Object> metadata;
}