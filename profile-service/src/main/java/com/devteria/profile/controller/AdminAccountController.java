package com.devteria.profile.controller;

import com.devteria.profile.dto.ApiResponse;
import com.devteria.profile.dto.request.AdminAccountRoleUpdateRequest;
import com.devteria.profile.dto.request.AdminAccountSearchRequest;
import com.devteria.profile.dto.response.AdminAccountDetailResponse;
import com.devteria.profile.dto.response.AdminAccountPageResponse;
import com.devteria.profile.dto.response.AdminAccountRoleResponse;
import com.devteria.profile.service.AdminAccountService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/admin/accounts")
@RequiredArgsConstructor
public class AdminAccountController {

    private final AdminAccountService adminAccountService;

    @GetMapping
    public ApiResponse<AdminAccountPageResponse> listAccounts(@ModelAttribute AdminAccountSearchRequest request) {
        return ApiResponse.<AdminAccountPageResponse>builder()
                .result(adminAccountService.getAccounts(request))
                .build();
    }

    @GetMapping("/{userId}")
    public ApiResponse<AdminAccountDetailResponse> getDetail(@PathVariable String userId) {
        return ApiResponse.<AdminAccountDetailResponse>builder()
                .result(adminAccountService.getDetail(userId))
                .build();
    }

    @GetMapping("/{userId}/roles")
    public ApiResponse<AdminAccountRoleResponse> getRoles(@PathVariable String userId) {
        return ApiResponse.<AdminAccountRoleResponse>builder()
                .result(adminAccountService.getRoles(userId))
                .build();
    }

    @PutMapping("/{userId}/roles")
    public ApiResponse<AdminAccountRoleResponse> updateRoles(
            @PathVariable String userId,
            @Valid @RequestBody AdminAccountRoleUpdateRequest request
    ) {
        return ApiResponse.<AdminAccountRoleResponse>builder()
                .result(adminAccountService.updateRoles(userId, request))
                .message("Roles updated successfully")
                .build();
    }
}
