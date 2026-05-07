package com.devteria.profile.exception;

public class InternalUserNotFoundException extends RuntimeException {
    public InternalUserNotFoundException(String message) {
        super(message);
    }
}
