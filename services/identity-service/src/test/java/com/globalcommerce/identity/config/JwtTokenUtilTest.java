package com.globalcommerce.identity.config;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class JwtTokenUtilTest {
    @Test
    void tokenHasExpectedSubjectAndRejectsTampering() {
        SecurityProperties properties = new SecurityProperties();
        properties.setSecret("0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef");
        properties.setIssuer("identity-test");
        properties.setAudience("api-test");
        JwtTokenUtil tokens = new JwtTokenUtil(properties);

        String token = tokens.generateToken("ada@example.com");

        assertEquals("ada@example.com", tokens.getUsernameFromToken(token));
        assertTrue(tokens.validateToken(token));
        String tampered = token.substring(0, token.length() - 2) + "xx";
        assertFalse(tokens.validateToken(tampered));
    }
}
