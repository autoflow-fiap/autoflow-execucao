package com.autoflowexecucao.infrastructure.security;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {
    private static final String SECRET = "test-secret-test-secret-test-secret-123456";
    private JwtService service;
    private SecretKey key;

    @BeforeEach
    void setUp() {
        service = new JwtService(SECRET);
        key = Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void extraiSubjectERoleDeTokenValido() {
        String token = token("usuario-1", "MECANICO");

        assertTrue(service.tokenValido(token));
        assertEquals("usuario-1", service.subject(token));
        assertEquals("MECANICO", service.role(token));
    }

    @Test
    void aceitaTokenSemRole() {
        String token = Jwts.builder().subject("usuario-2").signWith(key).compact();

        assertTrue(service.tokenValido(token));
        assertNull(service.role(token));
    }

    @Test
    void rejeitaTokensInvalidosExpiradosOuDeOutroSegredo() {
        String expirado = Jwts.builder()
                .subject("usuario")
                .expiration(Date.from(Instant.now().minusSeconds(60)))
                .signWith(key)
                .compact();
        String outroSegredo = Jwts.builder()
                .subject("usuario")
                .signWith(Keys.hmacShaKeyFor("outro-segredo-outro-segredo-outro-segredo-123"
                        .getBytes(StandardCharsets.UTF_8)))
                .compact();

        assertFalse(service.tokenValido("nao-e-um-jwt"));
        assertFalse(service.tokenValido(expirado));
        assertFalse(service.tokenValido(outroSegredo));
    }

    private String token(String subject, String role) {
        return Jwts.builder()
                .subject(subject)
                .claim("role", role)
                .expiration(Date.from(Instant.now().plusSeconds(300)))
                .signWith(key)
                .compact();
    }
}
