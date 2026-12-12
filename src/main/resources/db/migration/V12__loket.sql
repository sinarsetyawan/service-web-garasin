-- Master Loket per cabang + kolom loket pada antrian (diisi saat status CALLING)

CREATE TABLE public.loket (
    id            bigserial PRIMARY KEY,
    nomor_loket   integer NOT NULL,
    cabang_id     bigint NOT NULL REFERENCES public.cabang(id),
    perusahaan_id bigint REFERENCES public.perusahaan(id),
    status        varchar(1) DEFAULT '1',           -- '1'=aktif, '0'=nonaktif
    created_at    timestamp DEFAULT CURRENT_TIMESTAMP,
    updated_at    timestamp DEFAULT CURRENT_TIMESTAMP,
    created_by    bigint,
    updated_by    bigint,
    CONSTRAINT uq_loket_cabang_nomor UNIQUE (cabang_id, nomor_loket)
);

ALTER TABLE public.antrian ADD COLUMN loket_id bigint REFERENCES public.loket(id);
