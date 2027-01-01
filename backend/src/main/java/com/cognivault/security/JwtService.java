package com.cognivault.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.util.Date;

@Service
public class JwtService {

    private final SecretKey key;
    private final long accessExpiration;
    private final long refreshExpiration;

    public JwtService(
        @Value("${jwt.secret}") String secret,
        @Value("${jwt.access-expiration}") long accessExpiration,
        @Value("${jwt.refresh-expiration}") long refreshExpiration
    ) {
        this.key = Keys.hmacShaKeyFor(Decoders.BASE64.decode(secret));
        this.accessExpiration = accessExpiration;
        this.refreshExpiration = refreshExpiration;
    }

    public String generateAccessToken(UserDetails user) {
        return generateToken(user, "access", accessExpiration);
    }

    public String generateRefreshToken(UserDetails user) {
        return generateToken(user, "refresh", refreshExpiration);
    }

    private String generateToken(
        UserDetails user,
        String type,
        long expiration
    ) {
        Date now = new Date();

        return Jwts.builder()
            .subject(user.getUsername())
            .claim("type", type)
            .issuedAt(now)
            .expiration(new Date(now.getTime() + expiration))
            .signWith(key)
            .compact();
    }

    public String extractEmail(String token) {
        return extractClaims(token).getSubject();
    }

    public boolean isAccessTokenValid(
        String token,
        UserDetails user
    ) {
        Claims claims = extractClaims(token);

        return claims.getSubject().equals(user.getUsername())
            && "access".equals(claims.get("type"))
            && claims.getExpiration().after(new Date())
            && user.isEnabled();
    }

    public boolean isRefreshTokenValid(
        String token,
        UserDetails user
    ) {
        Claims claims = extractClaims(token);

        return claims.getSubject().equals(user.getUsername())
            && "refresh".equals(claims.get("type"))
            && claims.getExpiration().after(new Date())
            && user.isEnabled();
    }

    private Claims extractClaims(String token) {
        return Jwts.parser()
            .verifyWith(key)
            .build()
            .parseSignedClaims(token)
            .getPayload();
    }

    public long getAccessExpiration() {
        return accessExpiration;
    }
}