package com.devteria.profile.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;

import lombok.Getter;

@Getter
public enum ErrorCode {
    UNCATEGORIZED_EXCEPTION(9999, "Uncategorized error", HttpStatus.INTERNAL_SERVER_ERROR),
    INVALID_KEY(1001, "Uncategorized error", HttpStatus.BAD_REQUEST),
    USERNAME_EXISTED(1002, "Username already exists", HttpStatus.BAD_REQUEST),
    EMAIL_EXISTED(1005, "Email already exists", HttpStatus.BAD_REQUEST),
    INVALID_USERNAME(1003, "Username must be at least {min} characters", HttpStatus.BAD_REQUEST),
    INVALID_PASSWORD(1004, "Password must be at least {min} characters", HttpStatus.BAD_REQUEST),
    UNAUTHENTICATED(1006, "Unauthenticated", HttpStatus.UNAUTHORIZED),
    UNAUTHORIZED(1007, "You do not have permission", HttpStatus.FORBIDDEN),
    RATE_LIMIT_EXCEEDED(1008, "Too many login attempts", HttpStatus.TOO_MANY_REQUESTS),
    INVALID_INTERNAL_SECRET(1009, "Invalid internal secret", HttpStatus.FORBIDDEN),
    RESET_TOKEN_INVALID(1010, "Reset token is invalid or expired", HttpStatus.BAD_REQUEST),
    RESET_TOKEN_USED(1011, "Reset token has already been used", HttpStatus.BAD_REQUEST),
    USER_NOT_FOUND(1012, "User not found", HttpStatus.NOT_FOUND),
    ROLE_NOT_FOUND(1013,"Role not found" ,HttpStatus.NOT_FOUND ),

    // ─── Borrower Profile ──────────────────────────────────────────────────
    PROFILE_NOT_FOUND(2001, "Borrower profile not found", HttpStatus.NOT_FOUND),
    PROFILE_UNDER_REVIEW(2002, "Profile is currently under review. Please wait for admin decision.", HttpStatus.CONFLICT),
    PROFILE_NOT_READY(2003, "Profile is not ready for submission. Please complete all required fields.", HttpStatus.BAD_REQUEST),
    INVALID_INTEREST_RATE(2004, "Interest rate must be greater than 0", HttpStatus.BAD_REQUEST),
    REJECTION_REASON_REQUIRED(2005, "Rejection reason is required", HttpStatus.BAD_REQUEST),

    // ─── Camunda Process ───────────────────────────────────────────────────
    PROCESS_ALREADY_RUNNING(3001, "An approval process is already running for this borrower", HttpStatus.CONFLICT),
    PROCESS_NOT_FOUND(3002, "Process instance not found", HttpStatus.NOT_FOUND),
    TASK_NOT_FOUND(3003, "Task not found or already completed", HttpStatus.NOT_FOUND),
    TASK_NOT_ASSIGNED(3004, "Task is not assigned to you", HttpStatus.FORBIDDEN);
    ErrorCode(int code, String message, HttpStatusCode statusCode) {
        this.code = code;
        this.message = message;
        this.statusCode = statusCode;
    }

    private final int code;
    private final String message;
    private final HttpStatusCode statusCode;
}
