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

    // --- KHAI BÁO CÁC METADATA KEYS CHUẨN MỰC ---
    public static final String META_EMAIL = "email";
    public static final String META_FULL_NAME = "fullName";
    public static final String META_INTEREST_RATE = "interestRate";
    public static final String META_REJECTION_REASON = "rejectionReason";
    public static final String META_ACTOR = "actor";
    // -------------------------------------------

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

    // Đảm bảo chứa mọi thứ Consumer cần
    private Map<String, Object> metadata;
}