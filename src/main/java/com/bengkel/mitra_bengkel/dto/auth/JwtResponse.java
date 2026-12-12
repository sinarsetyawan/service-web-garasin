package com.bengkel.mitra_bengkel.dto.auth;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class JwtResponse {
    private String access_token;
    private String refresh_token;
    @Builder.Default
    private String token_type = "Bearer";
    private long expires_in;
    private Object user;
}