package com.Finverse.Payment.Dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class TransactionHistoryResponse {

    private String referenceNumber;
    private String type;
    private String otherPartyEmail;
    private BigDecimal amount;
    private String currency;
    private String status;
    private LocalDateTime createdAt;


    public TransactionHistoryResponse(String referenceNumber, String type, String otherPartyEmail, BigDecimal amount,
                                      String currency, String status, LocalDateTime createdAt) {
        this.referenceNumber = referenceNumber;
        this.type = type;
        this.otherPartyEmail = otherPartyEmail;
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

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getOtherPartyEmail() {
        return otherPartyEmail;
    }

    public void setOtherPartyEmail(String otherPartyEmail) {
        this.otherPartyEmail = otherPartyEmail;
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
