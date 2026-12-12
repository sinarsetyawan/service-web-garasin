-- 2FA Google Authenticator (TOTP) untuk SuperAdmin.
-- totp_secret  : secret base32 milik user (null = belum enroll).
-- totp_enabled : true = 2FA aktif, gate kode wajib dilewati tiap login.
ALTER TABLE users ADD COLUMN IF NOT EXISTS totp_secret VARCHAR(64);
ALTER TABLE users ADD COLUMN IF NOT EXISTS totp_enabled BOOLEAN NOT NULL DEFAULT FALSE;
