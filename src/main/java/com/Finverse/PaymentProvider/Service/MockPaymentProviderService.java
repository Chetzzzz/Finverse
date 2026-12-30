package com.Finverse.PaymentProvider.Service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.UUID;

@Service
public class MockPaymentProviderService {


    @Value("${payment.provider.mock-failure}")
    private boolean simulateFailure;


    public String processPayment(BigDecimal amount) {

        System.out.println("Processing payment through PayBridge: ₹" + amount);

        if (simulateFailure) {
            System.out.println("PayBridge Payment Failed");
            return null;
        }

        String providerReference = "PAYBRIDGE-" + UUID.randomUUID();

        System.out.println("PayBridge Payment Successful: " + providerReference);

        return providerReference;
    }

}
