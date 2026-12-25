package com.Finverse.Wallet.Dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class WalletResponse {

    private Long id;
    private BigDecimal balance;
    private String currency;
    private String status;
    private LocalDateTime createdAt;


    public WalletResponse(Long id, BigDecimal balance, String currency, String status, LocalDateTime createdAt) {
        this.id = id;
        this.balance = balance;
        this.currency = currency;
        this.status = status;
        this.createdAt = createdAt;
    }


    public Long getId() {
        return id;
    }

    public BigDecimal getBalance() {
        return balance;
    }

    public String getCurrency() {
        return currency;
    }

    public String getStatus() {
        return status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
