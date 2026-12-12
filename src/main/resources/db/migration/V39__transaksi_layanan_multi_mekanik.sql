CREATE TABLE IF NOT EXISTS transaksi_layanan_mekanik (
    id BIGSERIAL PRIMARY KEY,
    transaksi_layanan_id BIGINT NOT NULL REFERENCES transaksi_layanan(id) ON DELETE CASCADE,
    mekanik_id BIGINT NOT NULL REFERENCES mekanik(id),
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    UNIQUE (transaksi_layanan_id, mekanik_id)
);

CREATE INDEX IF NOT EXISTS idx_tlm_layanan ON transaksi_layanan_mekanik(transaksi_layanan_id);
CREATE INDEX IF NOT EXISTS idx_tlm_mekanik ON transaksi_layanan_mekanik(mekanik_id);

INSERT INTO transaksi_layanan_mekanik (transaksi_layanan_id, mekanik_id)
SELECT id, mekanik_id FROM transaksi_layanan
WHERE mekanik_id IS NOT NULL
  AND NOT EXISTS (
      SELECT 1 FROM transaksi_layanan_mekanik tlm
      WHERE tlm.transaksi_layanan_id = transaksi_layanan.id
        AND tlm.mekanik_id = transaksi_layanan.mekanik_id
  );

ALTER TABLE transaksi_layanan ALTER COLUMN mekanik_id DROP NOT NULL;
