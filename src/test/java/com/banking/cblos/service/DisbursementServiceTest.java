package com.banking.cblos.service;

import com.banking.cblos.model.Disbursement;
import com.banking.cblos.model.LoanApplication;
import com.banking.cblos.model.LoanStatus;
import com.banking.cblos.repository.DisbursementRepository;
import com.banking.cblos.repository.LoanApplicationRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DisbursementServiceTest {

    @Mock
    private LoanApplicationRepository loanRepo;

    @Mock
    private DisbursementRepository disbursementRepo;

    @InjectMocks
    private DisbursementService disbursementService;

    @Test
    void initiateDisbursement_fails_whenLoanNotApproved() {
        LoanApplication loan = new LoanApplication();
        loan.setApplicationId(301);
        loan.setStatus(LoanStatus.Pending);

        when(loanRepo.findById(301)).thenReturn(Optional.of(loan));

        RuntimeException ex = assertThrows(RuntimeException.class,
            () -> disbursementService.initiateDisbursementWithInterest(
                301, new BigDecimal("10000"), 12, new BigDecimal("12.0")
            ));

        assertTrue(ex.getMessage().contains("must be 'Approved'"));
    }

    @Test
    void initiateDisbursement_fails_whenAmountExceedsLoanAmount() {
        LoanApplication loan = new LoanApplication();
        loan.setApplicationId(302);
        loan.setStatus(LoanStatus.Approved);
        loan.setLoanAmount(new BigDecimal("50000"));

        when(loanRepo.findById(302)).thenReturn(Optional.of(loan));

        RuntimeException ex = assertThrows(RuntimeException.class,
            () -> disbursementService.initiateDisbursementWithInterest(
                302, new BigDecimal("60000"), 12, new BigDecimal("10.0")
            ));

        assertTrue(ex.getMessage().contains("exceeds approved loan amount"));
    }

    @Test
    void initiateDisbursement_fails_whenTenureInvalid() {
        LoanApplication loan = new LoanApplication();
        loan.setApplicationId(303);
        loan.setStatus(LoanStatus.Approved);
        loan.setLoanAmount(new BigDecimal("50000"));

        when(loanRepo.findById(303)).thenReturn(Optional.of(loan));

        RuntimeException ex = assertThrows(RuntimeException.class,
            () -> disbursementService.initiateDisbursementWithInterest(
                303, new BigDecimal("20000"), 0, new BigDecimal("10.0")
            ));

        assertTrue(ex.getMessage().contains("Invalid tenure"));
    }

    @Test
    void initiateDisbursement_success_savesScheduleJson() {
        LoanApplication loan = new LoanApplication();
        loan.setApplicationId(304);
        loan.setStatus(LoanStatus.Approved);
        loan.setLoanAmount(new BigDecimal("100000"));

        when(loanRepo.findById(304)).thenReturn(Optional.of(loan));
        when(disbursementRepo.save(any(Disbursement.class))).thenAnswer(inv -> inv.getArgument(0));

        Disbursement result = disbursementService.initiateDisbursementWithInterest(
            304,
            new BigDecimal("50000"),
            12,
            new BigDecimal("12.0")
        );

        assertNotNull(result);
        assertNotNull(result.getRepaymentSchedule());
        assertTrue(result.getRepaymentSchedule().contains("installmentNo"));

        ArgumentCaptor<Disbursement> captor = ArgumentCaptor.forClass(Disbursement.class);
        verify(disbursementRepo).save(captor.capture());
        assertNotNull(captor.getValue().getDisbursementDate());
    }
}
