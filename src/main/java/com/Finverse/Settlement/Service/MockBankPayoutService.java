package com.Finverse.Settlement.Service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.UUID;

@Service
public class MockBankPayoutService {


    @Value("${settlement.mock-failure:false}")
    private boolean simulateFailure;

    public String processPayout(
            BigDecimal amount,
            String accountNumber,
            String ifscCode) {

        System.out.println("Processing merchant bank payout: ₹" + amount);
        System.out.println("Destination account ending: "
                + accountNumber.substring(accountNumber.length() - 4));
        if (simulateFailure) {
            System.out.println("Bank payout failed");
            return null;
        }

        String payoutReference = "PAYOUT-" + UUID.randomUUID();

        System.out.println("Bank payout successful: " + payoutReference);

        return payoutReference;

    }
}