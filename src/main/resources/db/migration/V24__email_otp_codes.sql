-- Kode OTP verifikasi email (6 digit) yang dikirim ke email user setelah login.
-- Berbeda dari email_verification_tokens (link) — ini kode numerik ber-expiry pendek.
CREATE TABLE email_otp_codes (
    id          BIGSERIAL PRIMARY KEY,
    user_id     BIGINT      NOT NULL REFERENCES users (id),
    code_hash   VARCHAR(255) NOT NULL,
    expired_at  TIMESTAMP   NOT NULL,
    used        BOOLEAN     NOT NULL DEFAULT FALSE,
    attempts    INTEGER     NOT NULL DEFAULT 0,
    created_at  TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_email_otp_user ON email_otp_codes (user_id);
