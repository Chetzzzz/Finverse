package com.Finverse.Merchant.Dto;

import java.io.Serializable;

public class MerchantPublicProfileResponse implements Serializable   {

    private Long id;
    private String businessName;
    private String businessEmail;
    private String businessType;

    public MerchantPublicProfileResponse(Long id, String businessName, String businessEmail, String businessType) {
        this.id = id;
        this.businessName = businessName;
        this.businessEmail = businessEmail;
        this.businessType = businessType;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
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

    public String getBusinessType() {
        return businessType;
    }

    public void setBusinessType(String businessType) {
        this.businessType = businessType;
    }
}
