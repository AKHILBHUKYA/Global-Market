package com.globalcommerce.catalog.config;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;
import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

@Component
public class JwtTokenUtil {
    @Value("${jwt.secret}") private String secret;
    @Value("${jwt.expiration}") private Long expiration;
    @Value("${jwt.issuer}") private String issuer;
    @Value("${jwt.audience}") private String audience;

    @PostConstruct
    void validateConfiguration() {
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < 64)
            throw new IllegalStateException("JWT_SECRET must contain at least 64 UTF-8 bytes");
        if (expiration == null || expiration <= 0)
            throw new IllegalStateException("JWT expiration must be positive");
        if (issuer == null || issuer.isBlank() || audience == null || audience.isBlank())
            throw new IllegalStateException("JWT issuer and audience are required");
    }

    private SecretKey getSigningKey() {
        return Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    public String generateToken(Authentication authentication) {
        Object principal = authentication.getPrincipal();
        if (!(principal instanceof UserDetails userDetails))
            throw new IllegalArgumentException("Authenticated principal must implement UserDetails");
        Date now = new Date();
        return Jwts.builder().subject(userDetails.getUsername()).issuedAt(now)
                .expiration(new Date(now.getTime() + expiration)).issuer(issuer)
                .audience().add(audience).and().signWith(getSigningKey(), Jwts.SIG.HS512).compact();
    }

    public String getUsernameFromToken(String token) { return parse(token).getSubject(); }
    public Date getExpirationDateFromToken(String token) { return parse(token).getExpiration(); }

    public boolean validateToken(String token) {
        try { parse(token); return true; }
        catch (RuntimeException e) { return false; }
    }

    private io.jsonwebtoken.Claims parse(String token) {
        return Jwts.parser().verifyWith(getSigningKey()).requireIssuer(issuer).requireAudience(audience)
                .build().parseSignedClaims(token).getPayload();
    }
}
