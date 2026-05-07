package com.devteria.profile.service;

import com.devteria.profile.dto.request.BorrowerProfileRequest;
import com.devteria.profile.dto.response.BorrowerProfileResponse;
import com.devteria.profile.entity.ApprovalStatus;
import com.devteria.profile.entity.BorrowerProfile;
import com.devteria.profile.entity.User;
import com.devteria.profile.exception.AppException;
import com.devteria.profile.exception.ErrorCode;
import com.devteria.profile.repository.BorrowerProfileRepository;
import com.devteria.profile.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class BorrowerProfileService {

    private final BorrowerProfileRepository borrowerProfileRepository;
    private final UserRepository userRepository;

    /**
     * Borrower tạo hoặc cập nhật hồ sơ tài chính.
     * Nếu hồ sơ đang UNDER_REVIEW → không cho sửa (phải đợi kết quả).
     * Nếu hồ sơ là APPROVED → cho phép sửa (sẽ cần duyệt lại).
     */
    @Transactional
    public BorrowerProfileResponse createOrUpdateProfile(String username, BorrowerProfileRequest request) {
        User user = findUserByUsername(username);

        BorrowerProfile profile = borrowerProfileRepository.findByUserId(user.getId())
                .orElse(BorrowerProfile.builder()
                        .userId(user.getId())
                        .status(ApprovalStatus.DRAFT)
                        .build());

        // Cannot update while under review
        if (ApprovalStatus.UNDER_REVIEW.equals(profile.getStatus())) {
            throw new AppException(ErrorCode.PROFILE_UNDER_REVIEW);
        }

        // If updating an approved profile → reset to DRAFT (needs re-approval)
        if (ApprovalStatus.APPROVED.equals(profile.getStatus())) {
            log.info("User {} is updating an approved profile - resetting to DRAFT", username);
            profile.setStatus(ApprovalStatus.DRAFT);
            profile.setInterestRate(null);
            profile.setProcessInstanceId(null);
        }

        profile.setFullName(request.getFullName());
        profile.setMonthlyIncome(request.getMonthlyIncome());
        profile.setDtiRatio(request.getDtiRatio());

        BorrowerProfile saved = borrowerProfileRepository.save(profile);
        log.info("Profile saved for user={}, status={}", username, saved.getStatus());

        return toResponse(saved, user);
    }

    /**
     * Get current user's borrower profile.
     */
    @Transactional(readOnly = true)
    public BorrowerProfileResponse getMyProfile(String username) {
        User user = findUserByUsername(username);
        BorrowerProfile profile = borrowerProfileRepository.findByUserId(user.getId())
                .orElseThrow(() -> new AppException(ErrorCode.PROFILE_NOT_FOUND));
        return toResponse(profile, user);
    }

    /**
     * Get profile by userId (internal use).
     */
    @Transactional(readOnly = true)
    public BorrowerProfile getProfileByUserId(String userId) {
        return borrowerProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new AppException(ErrorCode.PROFILE_NOT_FOUND));
    }

    /**
     * Admin: Get all profiles under review.
     */
    @Transactional(readOnly = true)
    public List<BorrowerProfileResponse> getProfilesUnderReview() {
        return borrowerProfileRepository.findByStatus(ApprovalStatus.UNDER_REVIEW)
                .stream()
                .map(p -> {
                    User user = userRepository.findById(p.getUserId()).orElse(null);
                    return toResponse(p, user);
                })
                .toList();
    }

    /**
     * Mark profile as UNDER_REVIEW when Camunda process starts.
     */
    @Transactional
    public void markAsUnderReview(String userId, String processInstanceId) {
        BorrowerProfile profile = borrowerProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new AppException(ErrorCode.PROFILE_NOT_FOUND));
        profile.setStatus(ApprovalStatus.UNDER_REVIEW);
        profile.setProcessInstanceId(processInstanceId);
        borrowerProfileRepository.save(profile);
    }

    // ─── Mapping ───────────────────────────────────────────────────────────

    public BorrowerProfileResponse toResponse(BorrowerProfile p, User user) {
        return BorrowerProfileResponse.builder()
                .id(p.getId())
                .userId(p.getUserId())
                .username(user != null ? user.getUsername() : null)
                .email(user != null ? user.getEmail() : null)
                .fullName(p.getFullName())
                .monthlyIncome(p.getMonthlyIncome())
                .dtiRatio(p.getDtiRatio())
                .riskScore(p.getRiskScore())
                .riskCategory(p.getRiskCategory())
                .interestRate(p.getInterestRate())
                .status(p.getStatus())
                .rejectionReason(p.getRejectionReason())
                .rejectionCount(p.getRejectionCount())
                .processInstanceId(p.getProcessInstanceId())
                .createdAt(p.getCreatedAt())
                .updatedAt(p.getUpdatedAt())
                .build();
    }

    private User findUserByUsername(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));
    }
}