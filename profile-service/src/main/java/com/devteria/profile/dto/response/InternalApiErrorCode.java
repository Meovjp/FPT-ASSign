package com.devteria.profile.dto.response;

import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;

import lombok.Getter;

@Getter
public enum InternalApiErrorCode {
    OK("OK", "Success", HttpStatus.OK),
    USER_NOT_FOUND("USER_NOT_FOUND", "User not found", HttpStatus.NOT_FOUND),
    INVALID_SECRET("INVALID_SECRET", "Invalid internal secret", HttpStatus.FORBIDDEN),
    BACKEND_FAILURE("BACKEND_FAILURE", "Internal backend failure", HttpStatus.INTERNAL_SERVER_ERROR),
    INVALID_CREDENTIAL("INVALID_CREDENTIAL", "Invalid credential", HttpStatus.UNAUTHORIZED);

    private final String code;
    private final String message;
    private final HttpStatusCode statusCode;

    InternalApiErrorCode(String code, String message, HttpStatusCode statusCode) {
        this.code = code;
        this.message = message;
        this.statusCode = statusCode;
    }
}
