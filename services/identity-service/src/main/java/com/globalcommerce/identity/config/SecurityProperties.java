package com.globalcommerce.identity.config;

import jakarta.annotation.PostConstruct;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;

@Component
@ConfigurationProperties(prefix = "security.jwt")
public class SecurityProperties {
    private String secret;
    private long expiration = 86400000;
    private String issuer = "global-commerce-identity-service";
    private String audience = "global-commerce-api";

    @PostConstruct
    void validate() {
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < 64) {
            throw new IllegalStateException("JWT_SECRET must contain at least 64 UTF-8 bytes for HS512");
        }
        if (expiration <= 0) {
            throw new IllegalStateException("JWT_EXPIRATION_MS must be positive");
        }
    }

    public String getSecret() { return secret; }
    public void setSecret(String secret) { this.secret = secret; }
    public long getExpiration() { return expiration; }
    public void setExpiration(long expiration) { this.expiration = expiration; }
    public String getIssuer() { return issuer; }
    public void setIssuer(String issuer) { this.issuer = issuer; }
    public String getAudience() { return audience; }
    public void setAudience(String audience) { this.audience = audience; }
}
