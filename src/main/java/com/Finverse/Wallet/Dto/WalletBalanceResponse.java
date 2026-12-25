package com.Finverse.Wallet.Dto;

import java.math.BigDecimal;

public class WalletBalanceResponse {

    private BigDecimal balance;


    public WalletBalanceResponse(BigDecimal balance) {
        this.balance = balance;
    }

    public BigDecimal getBalance() {
        return balance;
    }
}
