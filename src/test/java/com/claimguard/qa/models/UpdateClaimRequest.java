package com.claimguard.qa.models;

import java.math.BigDecimal;

public class UpdateClaimRequest {
    private BigDecimal amountInr;
    private String description;

    public UpdateClaimRequest() {
    }

    public UpdateClaimRequest(BigDecimal amountInr, String description) {
        this.amountInr = amountInr;
        this.description = description;
    }

    public BigDecimal getAmountInr() {
        return amountInr;
    }

    public void setAmountInr(BigDecimal amountInr) {
        this.amountInr = amountInr;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}
