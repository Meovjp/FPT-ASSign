package com.devteria.profile.dto.response;

import com.devteria.profile.entity.ApprovalStatus;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
public class BorrowerProfileResponse {
    private String id;
    private String userId;
    private String username;
    private String email;

    private String fullName;
    private BigDecimal monthlyIncome;
    private Double dtiRatio;

    // System calculated
    private Integer riskScore;
    private String riskCategory;

    // Admin assigned
    private Double interestRate;

    // Process state
    private ApprovalStatus status;
    private String rejectionReason;
    private Integer rejectionCount;
    private String processInstanceId;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}