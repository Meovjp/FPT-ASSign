package com.devteria.profile.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;

import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class InternalApiResponse<T> {
    private String code;
    private String message;
    private T data;

    public static <T> InternalApiResponse<T> ok(T data) {
        return InternalApiResponse.<T>builder()
                .code(InternalApiErrorCode.OK.getCode())
                .message(InternalApiErrorCode.OK.getMessage())
                .data(data)
                .build();
    }

    public static <T> InternalApiResponse<T> error(InternalApiErrorCode errorCode) {
        return InternalApiResponse.<T>builder()
                .code(errorCode.getCode())
                .message(errorCode.getMessage())
                .build();
    }

    public static <T> InternalApiResponse<T> error(InternalApiErrorCode errorCode, String message) {
        return InternalApiResponse.<T>builder()
                .code(errorCode.getCode())
                .message(message)
                .build();
    }
}
