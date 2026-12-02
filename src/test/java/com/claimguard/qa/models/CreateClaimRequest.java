package com.claimguard.qa.models;

import java.math.BigDecimal;

public class CreateClaimRequest {
    private String policyId;
    private String claimType;
    private BigDecimal amountInr;
    private String hospitalOrVendor;
    private String description;

    public CreateClaimRequest() {
    }

    public CreateClaimRequest(String policyId, String claimType, BigDecimal amountInr, String hospitalOrVendor, String description) {
        this.policyId = policyId;
        this.claimType = claimType;
        this.amountInr = amountInr;
        this.hospitalOrVendor = hospitalOrVendor;
        this.description = description;
    }

    public String getPolicyId() {
        return policyId;
    }

    public void setPolicyId(String policyId) {
        this.policyId = policyId;
    }

    public String getClaimType() {
        return claimType;
    }

    public void setClaimType(String claimType) {
        this.claimType = claimType;
    }

    public BigDecimal getAmountInr() {
        return amountInr;
    }

    public void setAmountInr(BigDecimal amountInr) {
        this.amountInr = amountInr;
    }

    public String getHospitalOrVendor() {
        return hospitalOrVendor;
    }

    public void setHospitalOrVendor(String hospitalOrVendor) {
        this.hospitalOrVendor = hospitalOrVendor;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}
