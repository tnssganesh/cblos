package com.banking.cblos.service;

import com.banking.cblos.model.Approval;
import com.banking.cblos.model.ApprovalStatus;
import com.banking.cblos.model.CreditEvaluation;
import com.banking.cblos.model.LoanApplication;
import com.banking.cblos.model.LoanStatus;
import com.banking.cblos.repository.ApprovalRepository;
import com.banking.cblos.repository.CreditEvaluationRepository;
import com.banking.cblos.repository.LoanApplicationRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ApprovalServiceTest {

    @Mock
    private LoanApplicationRepository loanRepo;
    @Mock
    private ApprovalRepository approvalRepo;
    @Mock
    private CreditEvaluationRepository evalRepo;
    @Mock
    private DocumentService documentService;

    @InjectMocks
    private ApprovalService approvalService;

    @Test
    void requiredLevel_is1_forApproveL1() {
        CreditEvaluation eval = new CreditEvaluation();
        eval.setRecommendedAction("Approve-L1");
        when(evalRepo.findFirstByApplicationIdOrderByEvaluationDateDesc(101)).thenReturn(eval);

        assertEquals(1, approvalService.getRequiredFinalApprovalLevel(101));
    }

    @Test
    void requiredLevel_is2_forApproveL2() {
        CreditEvaluation eval = new CreditEvaluation();
        eval.setRecommendedAction("Approve-L2");
        when(evalRepo.findFirstByApplicationIdOrderByEvaluationDateDesc(102)).thenReturn(eval);

        assertEquals(2, approvalService.getRequiredFinalApprovalLevel(102));
    }

    @Test
    void requiredLevel_is3_forManualReview() {
        CreditEvaluation eval = new CreditEvaluation();
        eval.setRecommendedAction("Manual-Review");
        when(evalRepo.findFirstByApplicationIdOrderByEvaluationDateDesc(103)).thenReturn(eval);

        assertEquals(3, approvalService.getRequiredFinalApprovalLevel(103));
    }

    @Test
    void requiredLevel_isMinus1_forDecline() {
        CreditEvaluation eval = new CreditEvaluation();
        eval.setRecommendedAction("Decline");
        when(evalRepo.findFirstByApplicationIdOrderByEvaluationDateDesc(104)).thenReturn(eval);

        assertEquals(-1, approvalService.getRequiredFinalApprovalLevel(104));
    }

    @Test
    void processApproval_reject_setsLoanRejected() {
        LoanApplication loan = new LoanApplication();
        loan.setApplicationId(201);
        loan.setStatus(LoanStatus.Pending);

        CreditEvaluation eval = new CreditEvaluation();
        eval.setRecommendedAction("Approve-L2");

        when(loanRepo.findById(201)).thenReturn(Optional.of(loan));
        when(evalRepo.findFirstByApplicationIdOrderByEvaluationDateDesc(201)).thenReturn(eval);

        String result = approvalService.processApproval(201, 1, false, "Insufficient profile");

        assertTrue(result.contains("rejected"));
        assertEquals(LoanStatus.Rejected, loan.getStatus());
        verify(loanRepo).save(loan);
    }

    @Test
    void processApproval_level1_forLowRisk_marksApproved() {
        LoanApplication loan = new LoanApplication();
        loan.setApplicationId(202);
        loan.setStatus(LoanStatus.Pending);

        CreditEvaluation eval = new CreditEvaluation();
        eval.setRecommendedAction("Approve-L1");

        when(loanRepo.findById(202)).thenReturn(Optional.of(loan));
        when(evalRepo.findFirstByApplicationIdOrderByEvaluationDateDesc(202)).thenReturn(eval);
        when(documentService.approvalBlockingReason(202)).thenReturn(null);

        String result = approvalService.processApproval(202, 1, true, "All good");

        assertTrue(result.contains("fully approved at Level 1"));
        assertEquals(LoanStatus.Approved, loan.getStatus());
        verify(loanRepo).save(loan);
    }

    @Test
    void processApproval_level1_forMediumRisk_requiresLevel2() {
        LoanApplication loan = new LoanApplication();
        loan.setApplicationId(203);
        loan.setStatus(LoanStatus.Pending);

        CreditEvaluation eval = new CreditEvaluation();
        eval.setRecommendedAction("Approve-L2");

        when(loanRepo.findById(203)).thenReturn(Optional.of(loan));
        when(evalRepo.findFirstByApplicationIdOrderByEvaluationDateDesc(203)).thenReturn(eval);
        when(documentService.approvalBlockingReason(203)).thenReturn(null);

        String result = approvalService.processApproval(203, 1, true, "L1 done");

        assertTrue(result.contains("Proceed to Level 2"));
        verify(loanRepo, never()).save(loan);
    }

    @Test
    void processApproval_level2_withoutLevel1_isBlocked() {
        LoanApplication loan = new LoanApplication();
        loan.setApplicationId(204);

        CreditEvaluation eval = new CreditEvaluation();
        eval.setRecommendedAction("Approve-L2");

        when(loanRepo.findById(204)).thenReturn(Optional.of(loan));
        when(evalRepo.findFirstByApplicationIdOrderByEvaluationDateDesc(204)).thenReturn(eval);
        when(approvalRepo.existsByApplicationIdAndApprovalLevelAndApprovalStatus(204, 1, ApprovalStatus.Approved))
            .thenReturn(false);

        String result = approvalService.processApproval(204, 2, true, "Trying L2 first");

        assertTrue(result.contains("Level 1 approval required first"));
    }

    @Test
    void processApproval_level3_forManualReview_withoutLevel2_isBlocked() {
        LoanApplication loan = new LoanApplication();
        loan.setApplicationId(205);

        CreditEvaluation eval = new CreditEvaluation();
        eval.setRecommendedAction("Manual-Review");

        when(loanRepo.findById(205)).thenReturn(Optional.of(loan));
        when(evalRepo.findFirstByApplicationIdOrderByEvaluationDateDesc(205)).thenReturn(eval);
        when(approvalRepo.existsByApplicationIdAndApprovalLevelAndApprovalStatus(205, 1, ApprovalStatus.Approved))
            .thenReturn(true);
        when(approvalRepo.existsByApplicationIdAndApprovalLevelAndApprovalStatus(205, 2, ApprovalStatus.Approved))
            .thenReturn(false);

        String result = approvalService.processApproval(205, 3, true, "Trying L3 first");

        assertTrue(result.contains("Level 2 approval required first"));
    }

    @Test
    void processApproval_level3_forManualReview_marksApproved() {
        LoanApplication loan = new LoanApplication();
        loan.setApplicationId(206);
        loan.setStatus(LoanStatus.Pending);

        CreditEvaluation eval = new CreditEvaluation();
        eval.setRecommendedAction("Manual-Review");

        when(loanRepo.findById(206)).thenReturn(Optional.of(loan));
        when(evalRepo.findFirstByApplicationIdOrderByEvaluationDateDesc(206)).thenReturn(eval);
        when(approvalRepo.existsByApplicationIdAndApprovalLevelAndApprovalStatus(206, 1, ApprovalStatus.Approved))
            .thenReturn(true);
        when(approvalRepo.existsByApplicationIdAndApprovalLevelAndApprovalStatus(206, 2, ApprovalStatus.Approved))
            .thenReturn(true);

        String result = approvalService.processApproval(206, 3, true, "Final approval");

        assertTrue(result.contains("fully approved at Level 3"));
        assertEquals(LoanStatus.Approved, loan.getStatus());

        ArgumentCaptor<Approval> captor = ArgumentCaptor.forClass(Approval.class);
        verify(approvalRepo).save(captor.capture());
        assertEquals(3, captor.getValue().getApprovalLevel());
    }
}
