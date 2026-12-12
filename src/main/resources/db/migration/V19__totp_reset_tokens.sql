-- Token reset 2FA (TOTP) via email — meniru password_reset_tokens.
-- Dipakai SuperAdmin yang kehilangan akses Google Authenticator.
CREATE TABLE IF NOT EXISTS totp_reset_tokens (
    id          BIGSERIAL PRIMARY KEY,
    user_id     BIGINT NOT NULL REFERENCES users(id),
    token       VARCHAR(255) NOT NULL UNIQUE,
    expired_at  TIMESTAMP NOT NULL,
    used        BOOLEAN NOT NULL DEFAULT FALSE,
    created_at  TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_totp_reset_token ON totp_reset_tokens (token);
