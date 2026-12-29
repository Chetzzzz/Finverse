package com.Finverse.Merchant.Dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class MerchantStatementResponse {


    private String referenceNumber;
    private String customerEmail;
    private String merchantName;
    private BigDecimal amount;
    private String currency;
    private String status;
    private LocalDateTime createdAt;


    public MerchantStatementResponse(String referenceNumber, String customerEmail, String merchantName,
                                     BigDecimal amount, String currency, String status, LocalDateTime createdAt) {


        this.referenceNumber = referenceNumber;
        this.customerEmail = customerEmail;
        this.merchantName = merchantName;
        this.amount = amount;
        this.currency = currency;
        this.status = status;
        this.createdAt = createdAt;
    }


    public String getReferenceNumber() {
        return referenceNumber;
    }

    public void setReferenceNumber(String referenceNumber) {
        this.referenceNumber = referenceNumber;
    }

    public String getCustomerEmail() {
        return customerEmail;
    }

    public void setCustomerEmail(String customerEmail) {
        this.customerEmail = customerEmail;
    }

    public String getMerchantName() {
        return merchantName;
    }

    public void setMerchantName(String merchantName) {
        this.merchantName = merchantName;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
