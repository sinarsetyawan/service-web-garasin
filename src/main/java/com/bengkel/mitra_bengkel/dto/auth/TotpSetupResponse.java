package com.bengkel.mitra_bengkel.dto.auth;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Hasil enrollment 2FA: QR (data URI PNG) untuk discan Google Authenticator,
 * plus secret manual sebagai fallback input. otpauthUrl disertakan untuk debug.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TotpSetupResponse {
    private String qrDataUri;
    private String secret;
    private String otpauthUrl;
}
