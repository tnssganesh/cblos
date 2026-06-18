package com.banking.cblos.service;

import com.banking.cblos.model.CreditEvaluation;
import com.banking.cblos.model.LoanApplication;
import com.banking.cblos.repository.CreditEvaluationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
public class CreditEvaluationService {

    private final CreditEvaluationRepository evalRepo;

    public CreditEvaluationService(CreditEvaluationRepository evalRepo) {
        this.evalRepo = evalRepo;
    }

    // --- 1) Mock External Bureau Call (deterministic) ---
    private Integer fetchExternalCreditScore(String companyName) {
        // Deterministic mock: based on hash → 620..820
        int base = Math.abs(companyName == null ? 0 : companyName.hashCode());
        return 620 + (base % 201); // 620..820
    }

    // the older mapping logic is no longer used; we now follow the documented formula

    /**
     * Compute risk score according to specification document.
     * Initial score is 1.0 (perfect); deductions applied per rule.
     * Returns value between 0.0 and 1.0.
     */
    private double computeRiskScore(LoanApplication app, int bureauScore) {
        double score = 1.0;
        // credit score factor
        if (bureauScore < 600) score -= 0.3;
        else if (bureauScore < 700) score -= 0.1;

        // income factor (annual income below threshold)
        if (app.getAnnualIncome() != null && app.getAnnualIncome().doubleValue() < 50000) {
            score -= 0.2;
        }

        // loan amount factor (large requested loan)
        if (app.getLoanAmount() != null && app.getLoanAmount().compareTo(BigDecimal.valueOf(100000)) > 0) {
            score -= 0.1;
        }

        // clamp 0..1 and round two decimals
        score = Math.max(0.0, Math.min(1.0, score));
        return Math.round(score * 100.0) / 100.0;
    }

    private BigDecimal computeDebtToIncome(LoanApplication app) {
        if (app.getAnnualIncome() == null || app.getLoanAmount() == null || app.getAnnualIncome().doubleValue() == 0) {
            return BigDecimal.ZERO;
        }
        double ratio = app.getLoanAmount().doubleValue() / app.getAnnualIncome().doubleValue();
        return BigDecimal.valueOf(Math.round(ratio * 100.0) / 100.0);
    }

    private String gradeFromScore(double score) {
        if (score >= 0.85) return "A";
        if (score >= 0.75) return "B";
        if (score >= 0.60) return "C";
        if (score >= 0.45) return "D";
        return "E";
    }

    private String recommendationFromGrade(String grade) {
        return switch (grade) {
            case "A" -> "Approve-L1";
            case "B" -> "Approve-L2";
            case "C" -> "Manual-Review";
            case "D" -> "Manual-Review-Enhanced";
            default -> "Decline";
        };
    }

    @Transactional
    public CreditEvaluation evaluateCredit(LoanApplication app) {
        // 1) fetch external bureau score (mocked)
        int bureauScore = fetchExternalCreditScore(app.getCompanyName());

        // 2) compute riskScore using documented algorithm (0..1)
        double riskScore = computeRiskScore(app, bureauScore);

        // 3) calculate auxiliary metrics
        BigDecimal dti = computeDebtToIncome(app);
        String grade = gradeFromScore(riskScore);
        String recommendation = recommendationFromGrade(grade);

        // 4) build record
        CreditEvaluation eval = new CreditEvaluation();
        eval.setApplicationId(app.getApplicationId());
        eval.setCreditScore(bureauScore);
        eval.setRiskScore(BigDecimal.valueOf(riskScore));
        eval.setDebtToIncomeRatio(dti);
        eval.setRecommendedAction(recommendation);
        eval.setEvaluationDate(java.time.LocalDate.now());

        return evalRepo.save(eval);
    }

    public CreditEvaluation getLatest(Integer appId) {
        return evalRepo.findFirstByApplicationIdOrderByEvaluationDateDesc(appId);
    }

    // --- (Optional) Classic “risk” (higher=worse) helper if you ever need it ---
    public double calculateInternalRiskScore(Integer creditScore) {
        if (creditScore == null) return 0.0;
        // Example: higher creditScore -> lower internal risk.
        // Map 300..850 to 100..0 risk (inverse)
        int s = Math.max(300, Math.min(850, creditScore));
        double risk = 100.0 - ((s - 300) * (100.0 / 550.0));
        return Math.round(risk * 100.0) / 100.0;
    }
}