package com.example.bakery.service;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.UUID;

@Service
public class JwtService {

    private final SecretKey secretKey;
    private final long accessExpirationMinutes;
    private final long refreshExpirationDays;

    public JwtService(
            @Value("${jwt.secret}") String secret,
            @Value("${jwt.access-expiration-minutes}") long accessExpirationMinutes,
            @Value("${jwt.refresh-expiration-days}") long refreshExpirationDays) {
        this.secretKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.accessExpirationMinutes = accessExpirationMinutes;
        this.refreshExpirationDays = refreshExpirationDays;
    }

    // Создание access-токена
    public String generateAccessToken(String username) {
        Instant now = Instant.now();
        Instant expiry = now.plus(accessExpirationMinutes, ChronoUnit.MINUTES);
        return Jwts.builder()
                .subject(username)
                .id(UUID.randomUUID().toString()) // новый jti
                .claim("type", "access")
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiry))
                .signWith(secretKey)
                .compact();
    }

    // Создание refresh-токена
    public String generateRefreshToken(String username) {
        Instant now = Instant.now();
        Instant expiry = now.plus(refreshExpirationDays, ChronoUnit.DAYS);
        return Jwts.builder()
                .subject(username)
                .id(UUID.randomUUID().toString()) // новый jti
                .claim("type", "refresh")
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiry))
                .signWith(secretKey)
                .compact();
    }

    // Получение времени истечения (для сохранения в БД)
    public Instant getExpiration(String token) {
        return extractClaims(token).getExpiration().toInstant();
    }

    // Проверка access-токена (подпись, срок, claims, type)
    public boolean isValidAccessToken(String token) {
        try {
            Claims claims = extractClaims(token);
            return "access".equals(claims.get("type", String.class))
                    && claims.getSubject() != null
                    && claims.getId() != null;
        } catch (JwtException | IllegalArgumentException e) {
            return false;
        }
    }

    // Проверка refresh-токена (подпись, срок, claims, type)
    public boolean isValidRefreshToken(String token) {
        try {
            Claims claims = extractClaims(token);
            return "refresh".equals(claims.get("type", String.class))
                    && claims.getSubject() != null
                    && claims.getId() != null;
        } catch (JwtException | IllegalArgumentException e) {
            return false;
        }
    }

    // Извлечение username (subject)
    public String getUsername(String token) {
        return extractClaims(token).getSubject();
    }

    private Claims extractClaims(String token) {
        return Jwts.parser()
                .verifyWith(secretKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}