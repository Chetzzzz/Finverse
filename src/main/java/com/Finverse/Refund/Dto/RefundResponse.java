package com.Finverse.Refund.Dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class RefundResponse {

    private String message;
    private String originalReferenceNumber;
    private String refundReferenceNumber;
    private String customerEmail;
    private BigDecimal amount;
    private String status;
    private LocalDateTime createdAt;


    public RefundResponse(String message, String originalReferenceNumber,
                          String refundReferenceNumber, String customerEmail,
                          BigDecimal amount, String status, LocalDateTime createdAt) {

        this.message = message;
        this.originalReferenceNumber = originalReferenceNumber;
        this.refundReferenceNumber = refundReferenceNumber;
        this.customerEmail = customerEmail;
        this.amount = amount;
        this.status = status;
        this.createdAt = createdAt;
    }


    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getOriginalReferenceNumber() {
        return originalReferenceNumber;
    }

    public void setOriginalReferenceNumber(String originalReferenceNumber) {
        this.originalReferenceNumber = originalReferenceNumber;
    }

    public String getRefundReferenceNumber() {
        return refundReferenceNumber;
    }

    public void setRefundReferenceNumber(String refundReferenceNumber) {
        this.refundReferenceNumber = refundReferenceNumber;
    }

    public String getCustomerEmail() {
        return customerEmail;
    }

    public void setCustomerEmail(String customerEmail) {
        this.customerEmail = customerEmail;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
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
