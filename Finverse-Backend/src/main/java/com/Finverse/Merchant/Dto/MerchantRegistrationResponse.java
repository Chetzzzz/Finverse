package com.Finverse.Merchant.Dto;



public class MerchantRegistrationResponse {

    private String message;
    private String businessName;
    private String businessEmail;
    private String status;

    public MerchantRegistrationResponse(String message, String businessName, String businessEmail, String status) {
        this.message = message;
        this.businessName = businessName;
        this.businessEmail = businessEmail;
        this.status = status;
    }


    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getBusinessName() {
        return businessName;
    }

    public void setBusinessName(String businessName) {
        this.businessName = businessName;
    }

    public String getBusinessEmail() {
        return businessEmail;
    }

    public void setBusinessEmail(String businessEmail) {
        this.businessEmail = businessEmail;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
