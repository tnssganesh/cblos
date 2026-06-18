package com.banking.cblos.model.dto;

import java.math.BigDecimal;

public class DisbursementRequest {
    private Integer appId;
    private BigDecimal amount;      // disbursed principal
    private Integer months;         // tenure
    private BigDecimal annualRate;  // e.g., 12.00 for 12% p.a.

    public Integer getAppId() { return appId; }
    public void setAppId(Integer appId) { this.appId = appId; }

    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }

    public Integer getMonths() { return months; }
    public void setMonths(Integer months) { this.months = months; }

    public BigDecimal getAnnualRate() { return annualRate; }
    public void setAnnualRate(BigDecimal annualRate) { this.annualRate = annualRate; }
}