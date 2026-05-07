package com.devteria.profile.dto.response;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class ProcessStatusResponse {
    private String processInstanceId;
    private String status;         // RUNNING | COMPLETED
    private String currentTask;   // Current active task name
    private String borrowerUserId;
    private Integer riskScore;
    private String riskCategory;
    private Double interestRate;   // Only when APPROVED
}