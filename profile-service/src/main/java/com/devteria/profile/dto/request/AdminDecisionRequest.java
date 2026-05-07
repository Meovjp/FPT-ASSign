package com.devteria.profile.dto.request;

import lombok.Data;

/**
 * Request body for admin's approve/reject decision.
 * - Approve: interestRate is required (> 0)
 * - Reject : rejectionReason is required
 */
@Data
public class AdminDecisionRequest {

    // For approve
    private Double interestRate;

    // For reject
    private String rejectionReason;
}