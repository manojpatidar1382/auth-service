package com.example.authservice.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtUtilTest {

    private static final String SECRET = "XUoDvsKBC3JMgUNzg1IOfQyFuqhVc76Qqx7hT0X7eq6OGxnjwybmHPlxFI35HyY2";
    private static final String OTHER_SECRET = "c2VjcmV0LWtleS1mb3ItdGVzdGluZy1vbmx5LTEyMzQ1Njc4OTAtYWJjZGVm";

    private final JwtUtil jwtUtil = new JwtUtil(SECRET, 60_000, "auth-service");

    @Test
    void generatedTokenContainsExpectedClaims() {
        Claims claims = jwtUtil.parseToken(jwtUtil.generateToken("john_smith01", "ADMINISTRATOR"));

        assertThat(claims.getSubject()).isEqualTo("john_smith01");
        assertThat(claims.get(JwtUtil.ROLE_CLAIM, String.class)).isEqualTo("ADMINISTRATOR");
        assertThat(claims.getId()).isNotBlank();
        assertThat(claims.getExpiration()).isAfter(claims.getIssuedAt());
    }

    @Test
    void eachTokenHasUniqueId() {
        String first = jwtUtil.generateToken("john_smith01", "STANDARD_USER");
        String second = jwtUtil.generateToken("john_smith01", "STANDARD_USER");

        assertThat(jwtUtil.parseToken(first).getId()).isNotEqualTo(jwtUtil.parseToken(second).getId());
    }

    @Test
    void expiredTokenIsRejected() {
        JwtUtil shortLived = new JwtUtil(SECRET, -1_000, "auth-service");
        String token = shortLived.generateToken("john_smith01", "STANDARD_USER");

        assertThatThrownBy(() -> jwtUtil.parseToken(token)).isInstanceOf(ExpiredJwtException.class);
    }

    @Test
    void tokenSignedWithDifferentKeyIsRejected() {
        String token = new JwtUtil(OTHER_SECRET, 60_000, "auth-service").generateToken("john_smith01", "ADMINISTRATOR");

        assertThatThrownBy(() -> jwtUtil.parseToken(token)).isInstanceOf(JwtException.class);
    }

    @Test
    void tokenFromDifferentIssuerIsRejected() {
        String token = new JwtUtil(SECRET, 60_000, "someone-else").generateToken("john_smith01", "ADMINISTRATOR");

        assertThatThrownBy(() -> jwtUtil.parseToken(token)).isInstanceOf(JwtException.class);
    }
}
