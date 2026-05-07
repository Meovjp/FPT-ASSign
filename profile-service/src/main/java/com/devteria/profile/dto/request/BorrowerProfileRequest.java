// ────────────────────────────────────────────────────────────────────────────
// FILE: BorrowerProfileRequest.java
// ────────────────────────────────────────────────────────────────────────────
package com.devteria.profile.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class BorrowerProfileRequest {

    @NotBlank(message = "Full name is required")
    private String fullName;



    @NotNull(message = "Monthly income is required")
    @DecimalMin(value = "1000000.0", message = "Monthly income must be at least 1,000,000 VND")
    private BigDecimal monthlyIncome;

    @NotNull(message = "DTI ratio is required")
    private Double dtiRatio; // 0.0 → 1.0 (0% → 100%)
}