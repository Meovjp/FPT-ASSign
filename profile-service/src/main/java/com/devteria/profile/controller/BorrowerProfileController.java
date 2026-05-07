package com.devteria.profile.controller;

import com.devteria.profile.dto.ApiResponse;
import com.devteria.profile.dto.request.BorrowerProfileRequest;
import com.devteria.profile.dto.response.BorrowerProfileResponse;
import com.devteria.profile.dto.response.ProcessStatusResponse;
import com.devteria.profile.entity.User;
import com.devteria.profile.repository.UserRepository;
import com.devteria.profile.service.BorrowerProfileService;
import com.devteria.profile.service.CamundaWorkflowService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

/**
 * Borrower Profile Controller
 *
 * POST /borrower/profile           → Tạo/cập nhật hồ sơ tài chính
 * GET  /borrower/profile/me        → Xem hồ sơ của mình
 * POST /borrower/profile/submit    → Submit hồ sơ → start Camunda process
 * GET  /borrower/profile/status    → Xem trạng thái process hiện tại
 *
 * Admin only:
 * GET  /borrower/profile/all       → Xem tất cả hồ sơ đang chờ duyệt
 */
@RestController
@RequestMapping("/borrower/profile")
@RequiredArgsConstructor
public class BorrowerProfileController {

    private final BorrowerProfileService borrowerProfileService;
    private final CamundaWorkflowService camundaWorkflowService;
    private final UserRepository userRepository;

    /**
     * BORROWER: Tạo hoặc cập nhật thông tin hồ sơ tài chính.
     * Hồ sơ không tự động vào Camunda - cần gọi /submit sau.
     */
    @PostMapping
    public ApiResponse<BorrowerProfileResponse> createOrUpdateProfile(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody BorrowerProfileRequest request) {
        String username = jwt.getClaimAsString("preferred_username");

        BorrowerProfileResponse response =
                borrowerProfileService.createOrUpdateProfile(username, request);

        return ApiResponse.<BorrowerProfileResponse>builder()
                .result(response)
                .message("Profile saved successfully")
                .build();
    }

    /**
     * BORROWER: Xem hồ sơ của mình.
     */
    @GetMapping("/me")
    public ApiResponse<BorrowerProfileResponse> getMyProfile(@AuthenticationPrincipal Jwt jwt) {
        String username = jwt.getClaimAsString("preferred_username");
        return ApiResponse.<BorrowerProfileResponse>builder()
                .result(borrowerProfileService.getMyProfile(username))
                .build();
    }

    /**
     * BORROWER: Submit hồ sơ → khởi động Camunda approval process.
     *
     * Điều kiện:
     * - Hồ sơ phải tồn tại (đã tạo qua POST /borrower/profile)
     * - Hồ sơ không được đang UNDER_REVIEW
     */
    @PostMapping("/submit")
    public ApiResponse<String> submitForApproval(@AuthenticationPrincipal Jwt jwt) {
        String username = jwt.getClaimAsString("preferred_username");

        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("User not found"));

        String processInstanceId = camundaWorkflowService
                .startApprovalProcess(user.getId(), user.getUsername());

        return ApiResponse.<String>builder()
                .result(processInstanceId)
                .message("Profile submitted for approval. Process ID: " + processInstanceId)
                .build();
    }

    /**
     * BORROWER: Xem trạng thái Camunda process của mình.
     */
    @GetMapping("/status")
    public ApiResponse<ProcessStatusResponse> getMyProcessStatus(@AuthenticationPrincipal Jwt jwt) {
        String username = jwt.getClaimAsString("preferred_username");

        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("User not found"));

        BorrowerProfileResponse profile = borrowerProfileService.getMyProfile(username);

        if (profile.getProcessInstanceId() == null) {
            return ApiResponse.<ProcessStatusResponse>builder()
                    .message("No active process found. Please submit your profile first.")
                    .build();
        }

        ProcessStatusResponse status = camundaWorkflowService
                .getProcessStatus(profile.getProcessInstanceId());

        return ApiResponse.<ProcessStatusResponse>builder()
                .result(status)
                .build();
    }

    /**
     * ADMIN: Xem danh sách hồ sơ đang chờ duyệt.
     */
    @GetMapping("/all")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<List<BorrowerProfileResponse>> getProfilesUnderReview() {
        return ApiResponse.<List<BorrowerProfileResponse>>builder()
                .result(borrowerProfileService.getProfilesUnderReview())
                .build();
    }
}