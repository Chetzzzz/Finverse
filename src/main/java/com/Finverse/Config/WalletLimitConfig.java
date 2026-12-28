package com.Finverse.Config;


import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
@ConfigurationProperties(prefix = "finverse.wallet.limits")
public class WalletLimitConfig {


    private BigDecimal perTransaction;
    private BigDecimal dailyOutgoing;
    private BigDecimal maxBalance;
    private BigDecimal dailyTopUp;

    public BigDecimal getPerTransaction() {
        return perTransaction;
    }

    public void setPerTransaction(BigDecimal perTransaction) {
        this.perTransaction = perTransaction;
    }

    public BigDecimal getDailyOutgoing() {
        return dailyOutgoing;
    }

    public void setDailyOutgoing(BigDecimal dailyOutgoing) {
        this.dailyOutgoing = dailyOutgoing;
    }

    public BigDecimal getMaxBalance() {
        return maxBalance;
    }

    public void setMaxBalance(BigDecimal maxBalance) {
        this.maxBalance = maxBalance;
    }


    public BigDecimal getDailyTopUp() {
        return dailyTopUp;
    }

    public void setDailyTopUp(BigDecimal dailyTopUp) {
        this.dailyTopUp = dailyTopUp;
    }
}
