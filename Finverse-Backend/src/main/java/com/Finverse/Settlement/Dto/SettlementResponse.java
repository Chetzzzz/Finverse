package com.Finverse.Settlement.Dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public class SettlementResponse {

    private Long id;
    private String referenceNumber;
    private BigDecimal amount;
    private String status;
    private LocalDate periodStart;
    private LocalDate periodEnd;
    private String payoutReference;
    private LocalDateTime processedAt;

    public SettlementResponse(
            Long id,
            String referenceNumber,
            BigDecimal amount,
            String status,
            LocalDate periodStart,
            LocalDate periodEnd,
            String payoutReference,
            LocalDateTime processedAt) {

        this.id = id;
        this.referenceNumber = referenceNumber;
        this.amount = amount;
        this.status = status;
        this.periodStart = periodStart;
        this.periodEnd = periodEnd;
        this.payoutReference = payoutReference;
        this.processedAt = processedAt;
    }

    public Long getId() {
        return id;
    }

    public String getReferenceNumber() {
        return referenceNumber;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getStatus() {
        return status;
    }

    public LocalDate getPeriodStart() {
        return periodStart;
    }

    public LocalDate getPeriodEnd() {
        return periodEnd;
    }

    public String getPayoutReference() {
        return payoutReference;
    }

    public LocalDateTime getProcessedAt() {
        return processedAt;
    }
}