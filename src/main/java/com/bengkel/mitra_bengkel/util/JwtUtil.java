package com.bengkel.mitra_bengkel.util;

import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.Collections;
import java.util.function.Function;

@Component
public class JwtUtil {

    private static final Logger log = LoggerFactory.getLogger(JwtUtil.class);

    @Value("${jwt.secret:}")
    private String secret;

    @Value("${spring.profiles.active:}")
    private String activeProfile;

    // Fallback hanya untuk profile local — prod wajib set JWT_SECRET.
    private static final String LOCAL_DEV_SECRET = "local-dev-only-secret-key-0123456789abcdef";

    @jakarta.annotation.PostConstruct
    void validateSecret() {
        if (secret == null || secret.isBlank()) {
            if ("local".equals(activeProfile)) {
                log.warn("JWT_SECRET kosong — memakai fallback dev (profile local). JANGAN dipakai di production.");
                secret = LOCAL_DEV_SECRET;
            } else {
                throw new IllegalStateException(
                        "JWT_SECRET wajib di-set lewat environment variable (minimal 32 karakter acak).");
            }
        } else if (secret.getBytes().length < 32) {
            throw new IllegalStateException("JWT_SECRET terlalu pendek: minimal 32 byte untuk HMAC-SHA256.");
        }
    }

    @Value("${jwt.expiration:1800000}") // 30 minutes in milliseconds
    private Long expiration;

    @Value("${jwt.refresh-expiration:604800000}") // 7 days in milliseconds
    private Long refreshExpiration;

    @Value("${jwt.absolute-session-expiration:604800000}") // 7 hari — batas absolut sejak login pertama
    private Long absoluteSessionExpiration;

    public Long getExpiration() {
        return expiration;
    }

    public Long getRefreshExpiration() {
        return refreshExpiration;
    }

    public Long getAbsoluteSessionExpiration() {
        return absoluteSessionExpiration;
    }

    private final Set<String> blacklistedTokens = Collections.synchronizedSet(new HashSet<>());

    private SecretKey getSigningKey() {
        return Keys.hmacShaKeyFor(secret.getBytes());
    }

    public void blacklistToken(String token) {
        blacklistedTokens.add(token);
        log.info("Token blacklisted successfully");
    }

    public boolean isTokenBlacklisted(String token) {
        return blacklistedTokens.contains(token);
    }

    public String generateToken(String email, String role, Long userId, Long perusahaanId, Long cabangId) {
        return generateToken(email, role, userId, perusahaanId, cabangId, true, System.currentTimeMillis());
    }

    public String generateToken(String email, String role, Long userId, Long perusahaanId, Long cabangId,
            boolean mfa) {
        return generateToken(email, role, userId, perusahaanId, cabangId, mfa, System.currentTimeMillis());
    }

    public String generateToken(String email, String role, Long userId, Long perusahaanId, Long cabangId,
            Long loginAt) {
        return generateToken(email, role, userId, perusahaanId, cabangId, true, loginAt);
    }

    public String generateToken(String email, String role, Long userId, Long perusahaanId, Long cabangId,
            boolean mfa, Long loginAt) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("role", role);
        claims.put("userId", userId);
        if (perusahaanId != null)
            claims.put("perusahaan_id", perusahaanId);
        if (cabangId != null)
            claims.put("cabang_id", cabangId);
        claims.put("mfa", mfa);
        claims.put("loginAt", loginAt != null ? loginAt : System.currentTimeMillis());
        return createToken(claims, email);
    }

    public String generateRefreshToken(String email, Long userId, Long perusahaanId, Long cabangId) {
        return generateRefreshToken(email, userId, perusahaanId, cabangId, true, System.currentTimeMillis());
    }

    public String generateRefreshToken(String email, Long userId, Long perusahaanId, Long cabangId, boolean mfa) {
        return generateRefreshToken(email, userId, perusahaanId, cabangId, mfa, System.currentTimeMillis());
    }

    public String generateRefreshToken(String email, Long userId, Long perusahaanId, Long cabangId, boolean mfa,
            Long loginAt) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("userId", userId);
        claims.put("tokenType", "refresh");
        if (perusahaanId != null)
            claims.put("perusahaan_id", perusahaanId);
        if (cabangId != null)
            claims.put("cabang_id", cabangId);
        claims.put("mfa", mfa);
        claims.put("loginAt", loginAt != null ? loginAt : System.currentTimeMillis());
        return createRefreshToken(claims, email);
    }

    private String createToken(Map<String, Object> claims, String subject) {
        return Jwts.builder()
                .claims(claims)
                .subject(subject)
                .issuedAt(new Date(System.currentTimeMillis()))
                .expiration(new Date(System.currentTimeMillis() + expiration))
                .signWith(getSigningKey())
                .compact();
    }

    private String createRefreshToken(Map<String, Object> claims, String subject) {
        return Jwts.builder()
                .claims(claims)
                .subject(subject)
                .issuedAt(new Date(System.currentTimeMillis()))
                .expiration(new Date(System.currentTimeMillis() + refreshExpiration))
                .signWith(getSigningKey())
                .compact();
    }

    public String extractEmail(String token) {
        return extractClaim(token, Claims::getSubject);
    }

    public String extractRole(String token) {
        return extractClaim(token, claims -> claims.get("role", String.class));
    }

    public Long extractUserId(String token) {
        return extractClaim(token, claims -> {
            Object userIdClaim = claims.get("userId");
            if (userIdClaim instanceof Integer) {
                return ((Integer) userIdClaim).longValue();
            } else if (userIdClaim instanceof Long) {
                return (Long) userIdClaim;
            } else if (userIdClaim instanceof String) {
                return Long.parseLong((String) userIdClaim);
            }
            return null;
        });
    }

    public Long extractPerusahaanId(String token) {
        return extractClaim(token, claims -> {
            Object claimValue = claims.get("perusahaan_id");
            if (claimValue instanceof Integer) {
                return ((Integer) claimValue).longValue();
            } else if (claimValue instanceof Long) {
                return (Long) claimValue;
            } else if (claimValue instanceof String) {
                return Long.parseLong((String) claimValue);
            }
            return null;
        });
    }

    public Long extractLoginAt(String token) {
        return extractClaim(token, claims -> {
            Object claimValue = claims.get("loginAt");
            if (claimValue instanceof Integer) {
                return ((Integer) claimValue).longValue();
            } else if (claimValue instanceof Long) {
                return (Long) claimValue;
            } else if (claimValue instanceof String) {
                return Long.parseLong((String) claimValue);
            }
            return null;
        });
    }

    /** true bila sesi (dihitung dari loginAt) sudah melewati batas absolut. */
    public boolean isAbsoluteSessionExpired(long loginAt) {
        return (System.currentTimeMillis() - loginAt) > absoluteSessionExpiration;
    }

    public Long extractCabangId(String token) {
        return extractClaim(token, claims -> {
            Object claimValue = claims.get("cabang_id");
            if (claimValue instanceof Integer) {
                return ((Integer) claimValue).longValue();
            } else if (claimValue instanceof Long) {
                return (Long) claimValue;
            } else if (claimValue instanceof String) {
                return Long.parseLong((String) claimValue);
            }
            return null;
        });
    }

    public Date extractExpiration(String token) {
        return extractClaim(token, Claims::getExpiration);
    }

    /**
     * Status verifikasi 2FA dari klaim "mfa". Token lama tanpa klaim dianggap
     * sudah terverifikasi (true) agar tidak memblokir sesi yang sudah berjalan.
     */
    public boolean extractMfa(String token) {
        try {
            Boolean mfa = extractClaim(token, claims -> claims.get("mfa", Boolean.class));
            return mfa == null || mfa;
        } catch (Exception e) {
            return true;
        }
    }

    public <T> T extractClaim(String token, Function<Claims, T> claimsResolver) {
        final Claims claims = extractAllClaims(token);
        return claimsResolver.apply(claims);
    }

    private Claims extractAllClaims(String token) {
        try {
            return Jwts.parser()
                    .verifyWith(getSigningKey())
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
        } catch (ExpiredJwtException e) {
            log.error("JWT token expired: {}", e.getMessage());
            throw e;
        } catch (UnsupportedJwtException e) {
            log.error("JWT token unsupported: {}", e.getMessage());
            throw e;
        } catch (MalformedJwtException e) {
            log.error("JWT token malformed: {}", e.getMessage());
            throw e;
        } catch (SecurityException e) {
            log.error("JWT signature validation failed: {}", e.getMessage());
            throw e;
        } catch (IllegalArgumentException e) {
            log.error("JWT token compact of handler are invalid: {}", e.getMessage());
            throw e;
        }
    }

    private Boolean isTokenExpired(String token) {
        return extractExpiration(token).before(new Date());
    }

    public Boolean validateToken(String token, UserDetails userDetails) {
        final String email = extractEmail(token);
        return (email.equals(userDetails.getUsername()) && !isTokenExpired(token));
    }

    public Boolean validateToken(String token) {
        try {
            extractAllClaims(token);
            return !isTokenExpired(token);
        } catch (JwtException | IllegalArgumentException e) {
            log.error("JWT validation failed: {}", e.getMessage());
            return false;
        }
    }

    public Boolean isRefreshToken(String token) {
        try {
            String tokenType = extractClaim(token, claims -> claims.get("tokenType", String.class));
            return "refresh".equals(tokenType);
        } catch (JwtException | IllegalArgumentException e) {
            log.error("Failed to check token type: {}", e.getMessage());
            return false;
        }
    }
}