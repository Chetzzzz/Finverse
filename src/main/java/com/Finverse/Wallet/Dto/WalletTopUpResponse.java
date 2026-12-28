package com.Finverse.Wallet.Dto;

import java.math.BigDecimal;

public class WalletTopUpResponse {


    private String message;
    private String referenceNumber;
    private BigDecimal amount;
    private BigDecimal updatedBalance;
    private String status;


    public WalletTopUpResponse(String message, String referenceNumber, BigDecimal amount, BigDecimal updatedBalance, String status) {
        this.message = message;
        this.referenceNumber = referenceNumber;
        this.amount = amount;
        this.updatedBalance = updatedBalance;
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

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public BigDecimal getUpdatedBalance() {
        return updatedBalance;
    }

    public void setUpdatedBalance(BigDecimal updatedBalance) {
        this.updatedBalance = updatedBalance;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }


}
