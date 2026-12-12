package com.bengkel.mitra_bengkel.service;

import com.bengkel.mitra_bengkel.entity.Barang;
import com.bengkel.mitra_bengkel.entity.BarangStok;
import com.bengkel.mitra_bengkel.entity.Cabang;
import com.bengkel.mitra_bengkel.repository.BarangStokRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Optional;

/**
 * Helper terpusat untuk stok & harga per cabang (tabel barang_stok).
 * Harga efektif = override cabang jika ada, jika tidak harga default master.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class BarangStokService {

    private final BarangStokRepository barangStokRepository;

    /** Ambil baris stok cabang, buat baru (stok 0) bila belum ada. */
    public BarangStok getOrCreate(Barang barang, Long cabangId, Long perusahaanId) {
        return barangStokRepository.findByBarangIdAndCabangId(barang.getId(), cabangId)
                .orElseGet(() -> {
                    BarangStok bs = new BarangStok();
                    bs.setBarang(barang);
                    Cabang cabang = new Cabang();
                    cabang.setId(cabangId);
                    bs.setCabang(cabang);
                    bs.setPerusahaanId(perusahaanId);
                    bs.setStok(0);
                    bs.setStokMinimum(0);
                    bs.setStatus("AKTIF");
                    return barangStokRepository.save(bs);
                });
    }

    /** Nama efektif barang di cabang: override cabang bila ada, jika tidak nama master. */
    public String resolveNama(Barang barang, Long cabangId) {
        return barangStokRepository.findByBarangIdAndCabangId(barang.getId(), cabangId)
                .map(BarangStok::getNamaOverride)
                .filter(n -> n != null && !n.isBlank())
                .orElse(barang.getNamaBarang());
    }

    public int getStok(Long barangId, Long cabangId) {
        return barangStokRepository.findByBarangIdAndCabangId(barangId, cabangId)
                .map(bs -> bs.getStok() != null ? bs.getStok() : 0)
                .orElse(0);
    }

    public BigDecimal resolveHargaJual(Barang barang, Long cabangId) {
        return resolveHarga(barang.getId(), cabangId, true, barang.getHargaJual());
    }

    public BigDecimal resolveHargaBeli(Barang barang, Long cabangId) {
        return resolveHarga(barang.getId(), cabangId, false, barang.getHargaBeli());
    }

    private BigDecimal resolveHarga(Long barangId, Long cabangId, boolean jual, BigDecimal masterDefault) {
        Optional<BarangStok> bs = barangStokRepository.findByBarangIdAndCabangId(barangId, cabangId);
        BigDecimal override = bs.map(x -> jual ? x.getHargaJualOverride() : x.getHargaBeliOverride()).orElse(null);
        return override != null ? override : masterDefault;
    }
}
