package com.Finverse.Wallet.Dto;

import java.math.BigDecimal;

public class WalletTransferResponse {

    private String message;
    private String senderEmail;
    private String recipientEmail;
    private BigDecimal amount;
    private BigDecimal senderBalance;


    public WalletTransferResponse(String message, String senderEmail, String recipientEmail, BigDecimal amount, BigDecimal senderBalance) {
        this.message = message;
        this.senderEmail = senderEmail;
        this.recipientEmail = recipientEmail;
        this.amount = amount;
        this.senderBalance = senderBalance;
    }


    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getSenderEmail() {
        return senderEmail;
    }

    public void setSenderEmail(String senderEmail) {
        this.senderEmail = senderEmail;
    }

    public String getRecipientEmail() {
        return recipientEmail;
    }

    public void setRecipientEmail(String recipientEmail) {
        this.recipientEmail = recipientEmail;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public BigDecimal getSenderBalance() {
        return senderBalance;
    }

    public void setSenderBalance(BigDecimal senderBalance) {
        this.senderBalance = senderBalance;
    }
}
