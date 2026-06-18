package com.banking.cblos.model;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

@Entity
public class Disbursement {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer disbursementId;

    private Integer applicationId;
    private BigDecimal disbursedAmount;
    private LocalDate disbursementDate;

    @Column(columnDefinition = "TEXT")
    private String repaymentSchedule;

    // Getters and Setters
    public Integer getDisbursementId() { return disbursementId; }
    public void setDisbursementId(Integer disbursementId) { this.disbursementId = disbursementId; }

    public Integer getApplicationId() { return applicationId; }
    public void setApplicationId(Integer applicationId) { this.applicationId = applicationId; }

    public BigDecimal getDisbursedAmount() { return disbursedAmount; }
    public void setDisbursedAmount(BigDecimal disbursedAmount) { this.disbursedAmount = disbursedAmount; }

    public LocalDate getDisbursementDate() { return disbursementDate; }
    public void setDisbursementDate(LocalDate disbursementDate) { this.disbursementDate = disbursementDate; }

    public String getRepaymentSchedule() { return repaymentSchedule; }
    public void setRepaymentSchedule(String repaymentSchedule) { this.repaymentSchedule = repaymentSchedule; }
}