package com.Finverse.Merchant.Dto;

import java.math.BigDecimal;

public class MerchantPaymentResponse {

    private String message;
    private String referenceNumber;
    private String customerEmail;
    private String merchantName;
    private BigDecimal amount;
    private BigDecimal remainingBalance;
    private String status;


    public MerchantPaymentResponse(String message, String referenceNumber, String customerEmail, String merchantName,
                                   BigDecimal amount, BigDecimal remainingBalance, String status) {
        this.message = message;
        this.referenceNumber = referenceNumber;
        this.customerEmail = customerEmail;
        this.merchantName = merchantName;
        this.amount = amount;
        this.remainingBalance = remainingBalance;
        this.status = status;
    }


    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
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

    public BigDecimal getRemainingBalance() {
        return remainingBalance;
    }

    public void setRemainingBalance(BigDecimal remainingBalance) {
        this.remainingBalance = remainingBalance;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
