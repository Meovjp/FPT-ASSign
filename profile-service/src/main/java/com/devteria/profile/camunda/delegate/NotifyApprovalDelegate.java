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
 * Service Task: Notify Borrower - Profile Approved
 *
 * Triggered when admin approves the profile.
 * - Updates BorrowerProfile status to APPROVED
 * - Sets interestRate from process variable
 * - Sends congratulation email to borrower
 */
@Component("notifyApprovalDelegate")
@RequiredArgsConstructor
@Slf4j
public class NotifyApprovalDelegate implements JavaDelegate {

    private final BorrowerProfileRepository borrowerProfileRepository;
    private final UserRepository userRepository;
    private final EmailService emailService;

    @Override
    public void execute(DelegateExecution execution) {
        String borrowerUserId = (String) execution.getVariable("borrowerUserId");
        Double interestRate = (Double) execution.getVariable("interestRate");
        String riskCategory = (String) execution.getVariable("riskCategory");

        log.info("[Camunda] NotifyApproval - processId={}, borrowerUserId={}, interestRate={}",
                execution.getProcessInstanceId(), borrowerUserId, interestRate);

        BorrowerProfile profile = borrowerProfileRepository.findByUserId(borrowerUserId)
                .orElseThrow(() -> new RuntimeException("BorrowerProfile not found"));

        // Update profile status and interest rate
        profile.setStatus(ApprovalStatus.APPROVED);
        profile.setInterestRate(interestRate);
        profile.setRejectionReason(null);
        borrowerProfileRepository.save(profile);

        // Send email to borrower
        userRepository.findById(borrowerUserId).ifPresent(user -> {
            try {
                emailService.sendProfileApprovalEmail(user.getEmail(), profile, interestRate);

                log.info("[Camunda] Approval email sent to {}", user.getEmail());
            } catch (Exception e) {
                log.warn("[Camunda] Failed to send approval email to user {}: {}", borrowerUserId, e.getMessage());
            }
        });
    }


}