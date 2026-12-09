package com.globalcommerce.identity.dto;

import java.time.LocalDateTime;

public class LoginResponse {

    private String token;
    private String type = "Bearer";
    private LocalDateTime expiration;
    private String partyId;

    public LoginResponse() {}

    public LoginResponse(String token, String partyId) {
        this.token = token;
        this.partyId = partyId;
        this.expiration = LocalDateTime.now().plusHours(24);
    }

    public String getToken() {
        return token;
    }

    public void setToken(String token) {
        this.token = token;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public LocalDateTime getExpiration() {
        return expiration;
    }

    public void setExpiration(LocalDateTime expiration) {
        this.expiration = expiration;
    }

    public String getPartyId() {
        return partyId;
    }

    public void setPartyId(String partyId) {
        this.partyId = partyId;
    }
}
