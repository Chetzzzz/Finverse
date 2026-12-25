package com.Finverse.Auth.Dto;

public class LoginResponse {

    private String message;
    private String email;
    private String role;
    private String accessToken;
    private String tokenType;

    public LoginResponse(String message, String email, String role, String accessToken) {
        this.message = message;
        this.email = email;
        this.role = role;
        this.accessToken=accessToken;
        this.tokenType="Bearer";
    }

    public String getMessage() {
        return message;
    }

    public String getEmail() {
        return email;
    }

    public String getRole() {
        return role;
    }

    public String getAccessToken() {
        return accessToken;
    }

    public String getTokenType() {
        return tokenType;
    }

}
