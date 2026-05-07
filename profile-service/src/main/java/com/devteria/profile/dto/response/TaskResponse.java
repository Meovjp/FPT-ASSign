// ────────────────────────────────────────────────────────────────────────────
// FILE: TaskResponse.java
// ────────────────────────────────────────────────────────────────────────────
package com.devteria.profile.dto.response;

import lombok.Builder;
import lombok.Data;

import java.util.Date;

@Data
@Builder
public class TaskResponse {
    private String taskId;
    private String taskName;
    private String taskDefinitionKey;
    private String processInstanceId;
    private String assignee;
    private Date createTime;

    // Enriched from process variables
    private String borrowerUserId;
    private Integer riskScore;
    private String riskCategory;
}