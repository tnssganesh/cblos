package com.banking.cblos.service;

import com.banking.cblos.repository.ApprovalRepository;
import com.banking.cblos.repository.CreditEvaluationRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.banking.cblos.model.Approval;
import com.banking.cblos.model.ApprovalStatus;
import com.banking.cblos.model.LoanApplication;
import com.banking.cblos.model.LoanStatus;
import com.banking.cblos.model.CreditEvaluation;
import com.banking.cblos.repository.LoanApplicationRepository;

import jakarta.transaction.Transactional;

@Service
public class ApprovalService {

    @Autowired
    private LoanApplicationRepository loanRepo;

    @Autowired
    private ApprovalRepository approvalRepo;

    @Autowired
    private CreditEvaluationRepository evalRepo;

    @Autowired
    private DocumentService documentService;

    /**
     * Check if L2 is needed based on credit evaluation recommendation
     */
    public boolean isLevel2Required(Integer appId) {
        return getRequiredFinalApprovalLevel(appId) >= 2;
    }

    public int getRequiredFinalApprovalLevel(Integer appId) {
        CreditEvaluation eval = evalRepo.findFirstByApplicationIdOrderByEvaluationDateDesc(appId);
        if (eval == null) return 2; // conservative default

        String recommendation = eval.getRecommendedAction();
        if ("Approve-L1".equals(recommendation)) return 1;
        if ("Approve-L2".equals(recommendation)) return 2;
        if ("Manual-Review".equals(recommendation) || "Manual-Review-Enhanced".equals(recommendation)) return 3;
        if ("Decline".equals(recommendation)) return -1;

        return 2;
    }

    @Transactional
    public String processApproval(Integer appId, Integer level, boolean isApproved, String comments) {
        LoanApplication loan = loanRepo.findById(appId)
            .orElseThrow(() -> new RuntimeException("Loan not found"));

        if (level == null || level < 1 || level > 3) {
            return "Error: Approval level must be 1, 2, or 3.";
        }

        int requiredFinalLevel = getRequiredFinalApprovalLevel(appId);
        if (requiredFinalLevel == -1) {
            return "Error: Credit evaluation recommends decline. This loan cannot be approved.";
        }

        // business rule: manager can approve only after required docs are uploaded and validated
        if (level == 1 && isApproved) {
            String blockingReason = documentService.approvalBlockingReason(appId);
            if (blockingReason != null) {
                return "Error: " + blockingReason;
            }
        }

        // business rule: enforce sequence (L1 -> L2 -> L3)
        if (level > 1) {
            for (int priorLevel = 1; priorLevel < level; priorLevel++) {
                boolean priorDone = approvalRepo.existsByApplicationIdAndApprovalLevelAndApprovalStatus(
                    appId, priorLevel, ApprovalStatus.Approved
                );
                if (!priorDone) {
                    return "Error: Level " + priorLevel + " approval required first!";
                }
            }
        }

        if (level > requiredFinalLevel) {
            return "Error: This application requires approvals only up to Level " + requiredFinalLevel + ".";
        }

        // save current approval step
        Approval approval = new Approval();
        approval.setApplicationId(appId);
        approval.setApprovalLevel(level);
        approval.setApprovalStatus(isApproved ? ApprovalStatus.Approved : ApprovalStatus.Rejected);
        approval.setComments(comments);
        approval.setApprovalDate(java.time.LocalDate.now());
        approvalRepo.save(approval);

        // update LoanApplication status based on decision
        if (!isApproved) {
            // any rejection → final Rejected
            loan.setStatus(LoanStatus.Rejected);
            loanRepo.save(loan);
            return "Loan rejected at Level " + level + ".";
        }

        if (level == requiredFinalLevel) {
            loan.setStatus(LoanStatus.Approved);
            loanRepo.save(loan);
            return "Loan fully approved at Level " + level + " and ready for disbursement!";
        }

        int nextLevel = level + 1;
        return "Level " + level + " approved. Proceed to Level " + nextLevel + " for final approval.";
    }
}