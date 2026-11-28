package com.hospital.common;

import com.hospital.common.security.JwtUtil;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class JwtUtilTest {

    private static final String SECRET = "unit-test-secret-key-that-is-at-least-32-chars!!";

    private final JwtUtil jwtUtil = new JwtUtil(SECRET, 60_000);

    @Test
    void generatedToken_containsEmailAndRoleClaims() {
        String token = jwtUtil.generateToken(7L, "Asha", "asha@vhms.com", "DOCTOR");

        Claims claims = jwtUtil.parseToken(token);

        assertEquals("asha@vhms.com", claims.getSubject());
        assertEquals("DOCTOR", claims.get(JwtUtil.ROLE_CLAIM, String.class));
        assertEquals("Asha", claims.get("name", String.class));
        assertTrue(jwtUtil.isValid(token));
    }

    @Test
    void expiredToken_isRejected() {
        JwtUtil shortLived = new JwtUtil(SECRET, -1_000);   // already expired when created
        String token = shortLived.generateToken(1L, "A", "a@a.com", "PATIENT");

        assertFalse(jwtUtil.isValid(token));
        assertThrows(ExpiredJwtException.class, () -> jwtUtil.parseToken(token));
    }

    @Test
    void tamperedToken_isRejected() {
        String token = jwtUtil.generateToken(1L, "A", "a@a.com", "PATIENT");
        String tampered = token.substring(0, token.length() - 3) + "abc";

        assertFalse(jwtUtil.isValid(tampered));
        assertThrows(JwtException.class, () -> jwtUtil.parseToken(tampered));
    }

    @Test
    void tokenSignedWithAnotherSecret_isRejected() {
        JwtUtil other = new JwtUtil("another-secret-key-which-is-also-32-chars-long!!", 60_000);
        String foreign = other.generateToken(1L, "A", "a@a.com", "ADMIN");

        assertFalse(jwtUtil.isValid(foreign));
    }

    @Test
    void garbageAndNullTokens_areRejected() {
        assertFalse(jwtUtil.isValid("not-a-jwt"));
        assertFalse(jwtUtil.isValid(""));
        assertFalse(jwtUtil.isValid(null));
    }

    @Test
    void shortSecret_isRefused() {
        assertThrows(IllegalArgumentException.class, () -> new JwtUtil("too-short", 1000));
    }
}
