package com.devteria.profile.camunda.delegate;

import com.devteria.profile.entity.ApprovalStatus;
import com.devteria.profile.entity.BorrowerProfile;
import com.devteria.profile.entity.User;
import com.devteria.profile.repository.BorrowerProfileRepository;
import com.devteria.profile.repository.UserRepository;
import com.devteria.profile.service.EmailService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.camunda.bpm.engine.delegate.DelegateExecution;
import org.camunda.bpm.engine.delegate.JavaDelegate;
import org.springframework.stereotype.Component;

/**
 * Service Task: Notify Borrower - Profile Rejected
 *
 * Triggered when admin rejects the profile.
 * - Updates BorrowerProfile status to REJECTED
 * - Increments rejectionCount
 * - Sends rejection email with reason
 */
@Component("notifyRejectionDelegate")
@RequiredArgsConstructor
@Slf4j
public class NotifyRejectionDelegate implements JavaDelegate {

    private final BorrowerProfileRepository borrowerProfileRepository;
    private final UserRepository userRepository;
    private final EmailService emailService;

    @Override
    public void execute(DelegateExecution execution) {
        String borrowerUserId = (String) execution.getVariable("borrowerUserId");
        String rejectionReason = (String) execution.getVariable("rejectionReason");

        log.info("[Camunda] NotifyRejection - processId={}, borrowerUserId={}, reason={}",
                execution.getProcessInstanceId(), borrowerUserId, rejectionReason);

        BorrowerProfile profile = borrowerProfileRepository.findByUserId(borrowerUserId)
                .orElseThrow(() -> new RuntimeException("BorrowerProfile not found"));

        // Update profile status
        profile.setStatus(ApprovalStatus.REJECTED);
        profile.setRejectionReason(rejectionReason);
        profile.setRejectionCount(
                (profile.getRejectionCount() != null ? profile.getRejectionCount() : 0) + 1
        );
        borrowerProfileRepository.save(profile);

        // Send rejection email
        userRepository.findById(borrowerUserId).ifPresent(user -> {
            try {
                emailService.sendProfileRejectionEmail(user.getEmail(), profile, rejectionReason);
                log.info("[Camunda] Rejection email sent to {}", user.getEmail());
            } catch (Exception e) {
                log.warn("[Camunda] Failed to send rejection email to user {}: {}", borrowerUserId, e.getMessage());
            }
        });
    }


}