package com.example.aikb.user.api.dto;

public class LoginResponse {

    private String tokenName;
    private String tokenValue;
    private UserResponse user;

    public LoginResponse() {
    }

    public LoginResponse(String tokenName, String tokenValue, UserResponse user) {
        this.tokenName = tokenName;
        this.tokenValue = tokenValue;
        this.user = user;
    }

    public String getTokenName() {
        return tokenName;
    }

    public void setTokenName(String tokenName) {
        this.tokenName = tokenName;
    }

    public String getTokenValue() {
        return tokenValue;
    }

    public void setTokenValue(String tokenValue) {
        this.tokenValue = tokenValue;
    }

    public UserResponse getUser() {
        return user;
    }

    public void setUser(UserResponse user) {
        this.user = user;
    }
}
