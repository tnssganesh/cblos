package com.banking.cblos.service;

import com.banking.cblos.model.Disbursement;
import com.banking.cblos.model.LoanApplication;
import com.banking.cblos.model.LoanStatus;
import com.banking.cblos.repository.DisbursementRepository;
import com.banking.cblos.repository.LoanApplicationRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Service
public class DisbursementService {

    private final LoanApplicationRepository loanRepo;
    private final DisbursementRepository disbursementRepo;
    private final ObjectMapper mapper = new ObjectMapper();

    public DisbursementService(LoanApplicationRepository loanRepo,
                               DisbursementRepository disbursementRepo) {
        this.loanRepo = loanRepo;
        this.disbursementRepo = disbursementRepo;
    }

    // ===========================
    // Interest-based, EMI schedule
    // ===========================
    @Transactional
    public Disbursement initiateDisbursementWithInterest(Integer appId,
                                                         BigDecimal amount,
                                                         int months,
                                                         BigDecimal annualRate) {
        LoanApplication loan = loanRepo.findById(appId)
                .orElseThrow(() -> new RuntimeException("Loan not found"));

        // Rule 1: Only Approved loans
        if (loan.getStatus() != LoanStatus.Approved) {
            throw new RuntimeException("Loan must be 'Approved' before disbursement.");
        }

        // Rule 2: Disbursement amount <= approved loan amount
        if (amount.compareTo(loan.getLoanAmount()) > 0) {
            throw new RuntimeException("Disbursement amount exceeds approved loan amount!");
        }

        // Rule 3: Validate tenure & rate
        if (months <= 0 || months > 360) {
            throw new RuntimeException("Invalid tenure. Provide months between 1 and 360.");
        }
        if (annualRate == null
                || annualRate.compareTo(BigDecimal.ZERO) <= 0
                || annualRate.compareTo(new BigDecimal("50")) > 0) {
            throw new RuntimeException("Invalid annual rate. Provide a realistic % like 8.5 to 18.0");
        }

        // Build amortization
        AmortizationResult ar =
                buildAmortization(amount, annualRate, months, LocalDate.now().plusMonths(1));

        // Persist disbursement row
        Disbursement d = new Disbursement();
        d.setApplicationId(appId);
        d.setDisbursedAmount(amount);
        d.setDisbursementDate(LocalDate.now());
        d.setRepaymentSchedule(toJson(ar.rows)); // JSON string

        return disbursementRepo.save(d);
    }

    // ---------- Internal models for schedule ----------
    @SuppressWarnings("unused")
    private static class AmRow {
        public int installmentNo;
        public String dueDate;             // ISO (yyyy-MM-dd) for simple display
        public BigDecimal openingBalance;
        public BigDecimal interestComponent;
        public BigDecimal principalComponent;
        public BigDecimal installment;     // EMI (or adjusted last)
        public BigDecimal closingBalance;
    }

    @SuppressWarnings("unused")
    private static class AmortizationResult {
        List<AmRow> rows = new ArrayList<>();
        BigDecimal emi;
        BigDecimal totalInterest;
        BigDecimal totalPayment;
    }

    // ---------- Amortization builder (reducing balance EMI) ----------
    private AmortizationResult buildAmortization(BigDecimal principal,
                                                 BigDecimal annualRate,
                                                 int months,
                                                 LocalDate firstDueDate) {
        final MathContext MC = new MathContext(20, RoundingMode.HALF_UP);
        final int SCALE = 2;

        BigDecimal hundred = new BigDecimal("100");
        BigDecimal monthlyRate = annualRate
                .divide(hundred, 10, RoundingMode.HALF_UP)  // convert % to decimal
                .divide(new BigDecimal("12"), 10, RoundingMode.HALF_UP);

        // EMI = P * r * (1+r)^n / ((1+r)^n - 1)
        BigDecimal onePlusRPowerN = (BigDecimal.ONE.add(monthlyRate, MC)).pow(months, MC);
        BigDecimal numerator = principal.multiply(monthlyRate, MC).multiply(onePlusRPowerN, MC);
        BigDecimal denominator = onePlusRPowerN.subtract(BigDecimal.ONE, MC);
        BigDecimal emi = numerator.divide(denominator, SCALE, RoundingMode.HALF_UP);

        BigDecimal outstanding = principal;
        BigDecimal totalInterest = BigDecimal.ZERO;
        BigDecimal totalPayment = BigDecimal.ZERO;

        AmortizationResult result = new AmortizationResult();
        result.emi = emi;

        for (int i = 1; i <= months; i++) {
            AmRow row = new AmRow();
            row.installmentNo = i;
            row.dueDate = firstDueDate.plusMonths(i - 1).toString();
            row.openingBalance = outstanding.setScale(SCALE, RoundingMode.HALF_UP);

            BigDecimal interest = outstanding.multiply(monthlyRate, MC).setScale(SCALE, RoundingMode.HALF_UP);
            BigDecimal principalComp = emi.subtract(interest, MC).setScale(SCALE, RoundingMode.HALF_UP);

            // Last installment adjustment to close the residual because of rounding
            if (i == months) {
                principalComp = outstanding.setScale(SCALE, RoundingMode.HALF_UP);
            }

            BigDecimal closing = outstanding.subtract(principalComp, MC).setScale(SCALE, RoundingMode.HALF_UP);
            BigDecimal installment = principalComp.add(interest).setScale(SCALE, RoundingMode.HALF_UP);

            row.interestComponent = interest;
            row.principalComponent = principalComp;
            row.installment = installment;
            row.closingBalance = closing;

            result.rows.add(row);

            totalInterest = totalInterest.add(interest);
            totalPayment  = totalPayment.add(installment);
            outstanding   = closing;
        }

        result.totalInterest = totalInterest.setScale(SCALE, RoundingMode.HALF_UP);
        result.totalPayment  = totalPayment.setScale(SCALE, RoundingMode.HALF_UP);
        return result;
    }

    // ---------- JSON helper ----------
    private String toJson(Object o) {
        try {
            return mapper.writeValueAsString(o);
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Failed to serialize schedule JSON", e);
        }
    }
}