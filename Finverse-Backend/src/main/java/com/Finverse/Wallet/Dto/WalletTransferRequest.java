package com.Finverse.Wallet.Dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;


public class WalletTransferRequest {

    @NotBlank
    @Email
    private String recipientEmail;

    @NotNull
    @DecimalMin(value = "0.01")
    @Digits(integer = 17, fraction = 2)
    private BigDecimal amount;


    public WalletTransferRequest(BigDecimal amount, String recipientEmail) {
        this.amount = amount;
        this.recipientEmail = recipientEmail;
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
}
