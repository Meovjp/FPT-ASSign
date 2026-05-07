package com.devteria.profile.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.devteria.profile.dto.request.ValidatePasswordRequest;
import com.devteria.profile.dto.response.InternalApiErrorCode;
import com.devteria.profile.dto.response.InternalApiResponse;
import com.devteria.profile.dto.response.InternalUserResponse;
import com.devteria.profile.dto.response.InternalValidationResponse;
import com.devteria.profile.exception.InternalUserNotFoundException;
import com.devteria.profile.service.InternalAuthService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/internal/auth")
@RequiredArgsConstructor
public class InternalAuthController {

    private final InternalAuthService internalAuthService;

    @GetMapping("/users/{username}")
    public ResponseEntity<InternalApiResponse<InternalUserResponse>> getByUsername(@PathVariable String username) {
        try {
            return ResponseEntity.ok(InternalApiResponse.ok(internalAuthService.findUserByUsername(username)));
        } catch (InternalUserNotFoundException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(InternalApiResponse.error(InternalApiErrorCode.USER_NOT_FOUND, e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(InternalApiResponse.error(InternalApiErrorCode.BACKEND_FAILURE, e.getMessage()));
        }
    }

    @GetMapping("/users/id/{id}")
    public ResponseEntity<InternalApiResponse<InternalUserResponse>> getById(@PathVariable String id) {
        try {
            return ResponseEntity.ok(InternalApiResponse.ok(internalAuthService.findUserById(id)));
        } catch (InternalUserNotFoundException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(InternalApiResponse.error(InternalApiErrorCode.USER_NOT_FOUND, e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(InternalApiResponse.error(InternalApiErrorCode.BACKEND_FAILURE, e.getMessage()));
        }
    }

    @GetMapping("/users")
    public ResponseEntity<InternalApiResponse<InternalUserResponse>> getByEmail(@RequestParam String email) {
        try {
            return ResponseEntity.ok(InternalApiResponse.ok(internalAuthService.findUserByEmail(email)));
        } catch (InternalUserNotFoundException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(InternalApiResponse.error(InternalApiErrorCode.USER_NOT_FOUND, e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(InternalApiResponse.error(InternalApiErrorCode.BACKEND_FAILURE, e.getMessage()));
        }
    }

    @PostMapping("/validate")
    public ResponseEntity<InternalApiResponse<InternalValidationResponse>> validate(
            @RequestBody ValidatePasswordRequest request) {
        try {
            return ResponseEntity.ok(InternalApiResponse.ok(internalAuthService.validatePassword(request)));
        } catch (InternalUserNotFoundException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(InternalApiResponse.error(InternalApiErrorCode.USER_NOT_FOUND, e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(InternalApiResponse.error(InternalApiErrorCode.BACKEND_FAILURE, e.getMessage()));
        }
    }

    @PostMapping("/update-password")
    public ResponseEntity<InternalApiResponse<Void>> updatePassword(@RequestBody ValidatePasswordRequest request) {
        try {
            internalAuthService.updatePassword(request);
            return ResponseEntity.ok(InternalApiResponse.ok(null));
        } catch (InternalUserNotFoundException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(InternalApiResponse.error(InternalApiErrorCode.USER_NOT_FOUND, e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(InternalApiResponse.error(InternalApiErrorCode.BACKEND_FAILURE, e.getMessage()));
        }
    }
}
