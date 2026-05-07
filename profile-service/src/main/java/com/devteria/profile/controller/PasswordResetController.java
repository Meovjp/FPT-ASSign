package com.devteria.profile.controller;

import jakarta.validation.Valid;

import org.springframework.web.bind.annotation.*;

import com.devteria.profile.dto.ApiResponse;
import com.devteria.profile.dto.request.ForgotPasswordRequest;
import com.devteria.profile.dto.request.ResetPasswordRequest;
import com.devteria.profile.dto.request.VerifyResetTokenRequest;
import com.devteria.profile.dto.response.ForgotPasswordResponse;
import com.devteria.profile.dto.response.VerifyResetTokenResponse;
import com.devteria.profile.service.PasswordResetService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class PasswordResetController {

    private final PasswordResetService passwordResetService;

    @PostMapping("/forgot-password")
    public ApiResponse<ForgotPasswordResponse> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        return ApiResponse.<ForgotPasswordResponse>builder()
                .result(passwordResetService.requestReset(request))
                .build();
    }

    @PostMapping("/verify-reset-token")
    public ApiResponse<VerifyResetTokenResponse> verifyToken(@Valid @RequestBody VerifyResetTokenRequest request) {
        return ApiResponse.<VerifyResetTokenResponse>builder()
                .result(passwordResetService.verifyToken(request))
                .build();
    }

    @PostMapping("/reset-password")
    public ApiResponse<?> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        passwordResetService.resetPassword(request);
        return ApiResponse.builder()
                .message("Password has been reset successfully")
                .build();
    }
}
