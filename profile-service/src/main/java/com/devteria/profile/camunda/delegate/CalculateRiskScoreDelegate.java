package com.devteria.profile.camunda.delegate;

import com.devteria.profile.entity.BorrowerProfile;
import com.devteria.profile.repository.BorrowerProfileRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.camunda.bpm.engine.delegate.DelegateExecution;
import org.camunda.bpm.engine.delegate.JavaDelegate;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * Service Task: Calculate Risk Score
 *
 * Input variables  : borrowerUserId (String)
 * Output variables : riskScore (Integer), riskCategory (String)
 *
 * Risk formula (simple scoring):
 *   - Base score: 650
 *   - DTI > 0.4 → -100 | DTI < 0.2 → +50
 *   - Income < 10M → -50  | Income > 30M → +50
 *   - Each rejection → -30
 *
 * Category:
 *   score ≥ 720 → A (Low risk)
 *   score ≥ 650 → B (Medium risk)
 *   score <  650 → C (High risk)
 */
@Component("calculateRiskScoreDelegate")
@RequiredArgsConstructor
@Slf4j
public class CalculateRiskScoreDelegate implements JavaDelegate {

    private final BorrowerProfileRepository borrowerProfileRepository;

    @Override
    public void execute(DelegateExecution execution) {
        String borrowerUserId = (String) execution.getVariable("borrowerUserId");
        log.info("[Camunda] CalculateRiskScore - processId={}, borrowerUserId={}",
                execution.getProcessInstanceId(), borrowerUserId);

        BorrowerProfile profile = borrowerProfileRepository.findByUserId(borrowerUserId)
                .orElseThrow(() -> new RuntimeException("BorrowerProfile not found for userId=" + borrowerUserId));

        int score = calculateScore(profile);
        String category = resolveCategory(score);

        // Persist to DB
        profile.setRiskScore(score);
        profile.setRiskCategory(category);
        borrowerProfileRepository.save(profile);

        // Set Camunda process variables
        execution.setVariable("riskScore", score);
        execution.setVariable("riskCategory", category);
        execution.setVariable("rejectionCount", profile.getRejectionCount());

        log.info("[Camunda] Risk calculated: borrowerUserId={}, score={}, category={}",
                borrowerUserId, score, category);
    }

    private int calculateScore(BorrowerProfile profile) {
        int score = 650;

        if (profile.getDtiRatio() != null) {
            if (profile.getDtiRatio() > 0.4) score -= 100;
            else if (profile.getDtiRatio() < 0.2) score += 50;
        }

        if (profile.getMonthlyIncome() != null) {
            double income = profile.getMonthlyIncome().doubleValue();
            if (income < 10_000_000) score -= 50;
            else if (income > 30_000_000) score += 50;
        }

        // Penalty for repeated rejections
        if (profile.getRejectionCount() != null && profile.getRejectionCount() > 0) {
            score -= profile.getRejectionCount() * 30;
        }

        return Math.max(300, Math.min(850, score));
    }

    private String resolveCategory(int score) {
        if (score >= 720) return "A";
        if (score >= 650) return "B";
        return "C";
    }
}