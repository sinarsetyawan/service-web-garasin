package com.bengkel.mitra_bengkel.security;

import jakarta.servlet.http.HttpServletRequest;
import lombok.Getter;
import org.springframework.security.web.authentication.WebAuthenticationDetails;

@Getter
public class JwtAuthenticationDetails extends WebAuthenticationDetails {

    private final Long userId;
    private final String role;
    private final String token;
    private final Long perusahaanId;
    private final Long cabangId;
    private final boolean mfaVerified;
    private final Long loginAt;

    public JwtAuthenticationDetails(HttpServletRequest request, Long userId, String role, String token,
            Long perusahaanId, Long cabangId, boolean mfaVerified, Long loginAt) {
        super(request);
        this.userId = userId;
        this.role = role;
        this.token = token;
        this.perusahaanId = perusahaanId;
        this.cabangId = cabangId;
        this.mfaVerified = mfaVerified;
        this.loginAt = loginAt;
    }
}