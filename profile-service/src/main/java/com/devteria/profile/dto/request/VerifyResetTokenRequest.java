package com.devteria.profile.dto.request;

import jakarta.validation.constraints.NotBlank;

import lombok.Data;

@Data
public class VerifyResetTokenRequest {
    @NotBlank
    private String token;
}
