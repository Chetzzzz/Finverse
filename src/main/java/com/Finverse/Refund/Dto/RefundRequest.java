package com.Finverse.Refund.Dto;

import jakarta.validation.constraints.NotBlank;

public class RefundRequest {

    @NotBlank(message = "Transaction reference number is required")
    private String referenceNumber;



    public RefundRequest() {
    }



    public String getReferenceNumber() {
        return referenceNumber;
    }

    public void setReferenceNumber(String referenceNumber) {
        this.referenceNumber = referenceNumber;
    }


}
