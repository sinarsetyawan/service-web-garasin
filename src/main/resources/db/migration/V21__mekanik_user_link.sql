-- =============================================================================
-- V21: Tautan mekanik <-> akun login (users).
--
-- Mekanik kini dapat memiliki akun login: dibuat dari halaman user/cabang dengan
-- role "Mekanik". Kolom user_id menautkan record mekanik ke user login-nya.
-- Nullable karena mekanik lama (tanpa login) tetap valid. UNIQUE agar satu user
-- hanya tertaut ke satu record mekanik.
-- =============================================================================

ALTER TABLE public.mekanik ADD COLUMN IF NOT EXISTS user_id bigint;

ALTER TABLE public.mekanik
    ADD CONSTRAINT uq_mekanik_user UNIQUE (user_id);

ALTER TABLE public.mekanik
    ADD CONSTRAINT fk_mekanik_user FOREIGN KEY (user_id) REFERENCES public.users (id);

CREATE INDEX IF NOT EXISTS idx_mekanik_user ON public.mekanik (user_id);
