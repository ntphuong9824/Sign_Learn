package com.signlearn.config;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.security.Key;
import java.util.Base64;
import java.util.Date;

import io.jsonwebtoken.*;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.security.Key;
import java.util.Base64;
import java.util.Date;

/**
 * JwtConfig — tạo và xác thực JWT tokens.
 *
 * Hai loại token:
 *   Access Token  — hết hạn sau 24h, dùng cho mọi API call
 *   Refresh Token — hết hạn sau 30 ngày, dùng để lấy access token mới
 *
 * Cả hai đều được ký bằng cùng HMAC-SHA256 secret key.
 * Phân biệt bằng claim "type": "access" hoặc "refresh".
 */
@Component
@Slf4j
public class JWTConfig {

    @Value("${jwt.secret}")
    private String secretKey;

    @Value("${jwt.expiration:86400000}")
    private long accessTokenExpiration;                  // Default: 24h

    private static final long REFRESH_TOKEN_EXPIRATION
            = 30L * 24 * 60 * 60 * 1000;                   // 30 ngày (ms)

    // ─────────────────────────────────────────────────────────────────────────
    // GENERATE
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Tạo access token với subject = email, hết hạn sau 24h.
     */
    public String generateAccessToken(String email) {
        return buildToken(email, accessTokenExpiration, "access");
    }

    /**
     * Tạo refresh token với subject = email, hết hạn sau 30 ngày.
     */
    public String generateRefreshToken(String email) {
        return buildToken(email, REFRESH_TOKEN_EXPIRATION, "refresh");
    }

    // ─────────────────────────────────────────────────────────────────────────
    // EXTRACT
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Lấy email (subject) từ token.
     * Ném JwtException nếu token không hợp lệ.
     */
    public String extractEmail(String token) {
        return getClaims(token).getSubject();
    }

    // ─────────────────────────────────────────────────────────────────────────
    // VALIDATE
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Kiểm tra access token: chữ ký hợp lệ + chưa hết hạn + đúng type.
     */
    public boolean isAccessTokenValid(String token) {
        return isTokenValid(token) && "access".equals(extractType(token));
    }

    /**
     * Kiểm tra refresh token: chữ ký hợp lệ + chưa hết hạn + đúng type.
     */
    public boolean isRefreshTokenValid(String token) {
        return isTokenValid(token) && "refresh".equals(extractType(token));
    }

    /**
     * Kiểm tra token: chữ ký hợp lệ + chưa hết hạn.
     * Trả về false thay vì ném exception để caller dễ xử lý.
     */
    public boolean isTokenValid(String token) {
        try {
            Claims claims = getClaims(token);
            return !claims.getExpiration().before(new Date());
        } catch (ExpiredJwtException e) {
            log.debug("Token hết hạn: {}", e.getMessage());
            return false;
        } catch (JwtException | IllegalArgumentException e) {
            log.debug("Token không hợp lệ: {}", e.getMessage());
            return false;
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // PRIVATE
    // ─────────────────────────────────────────────────────────────────────────

    private String buildToken(String subject, long expirationMs, String type) {
        long now = System.currentTimeMillis();
        return Jwts.builder()
                .setSubject(subject)
                .claim("type", type)
                .setIssuedAt(new Date(now))
                .setExpiration(new Date(now + expirationMs))
                .signWith(getSigningKey(), SignatureAlgorithm.HS256)
                .compact();
    }

    private Claims getClaims(String token) {
        return Jwts.parserBuilder()
                .setSigningKey(getSigningKey())
                .build()
                .parseClaimsJws(token)
                .getBody();
    }

    private String extractType(String token) {
        try {
            return (String) getClaims(token).get("type");
        } catch (Exception e) {
            return null;
        }
    }

    private Key getSigningKey() {
        // Base64 encode secret để đảm bảo đủ entropy cho HMAC-SHA256
        String base64Secret = Base64.getEncoder()
                .encodeToString(secretKey.getBytes());
        byte[] keyBytes = Decoders.BASE64.decode(base64Secret);
        return Keys.hmacShaKeyFor(keyBytes);
    }
}