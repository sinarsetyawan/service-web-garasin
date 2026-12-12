package com.bengkel.mitra_bengkel.service;

import com.bengkel.mitra_bengkel.entity.Cabang;
import com.bengkel.mitra_bengkel.entity.Layanan;
import com.bengkel.mitra_bengkel.entity.LayananCabang;
import com.bengkel.mitra_bengkel.repository.LayananCabangRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Transactional
public class LayananCabangService {

    private final LayananCabangRepository layananCabangRepository;

    public LayananCabang getOrCreate(Layanan layanan, Long cabangId, Long perusahaanId) {
        return layananCabangRepository.findByLayananIdAndCabangId(layanan.getId(), cabangId)
                .orElseGet(() -> {
                    LayananCabang lc = new LayananCabang();
                    lc.setLayanan(layanan);
                    Cabang cabang = new Cabang();
                    cabang.setId(cabangId);
                    lc.setCabang(cabang);
                    lc.setPerusahaanId(perusahaanId);
                    lc.setStatus("AKTIF");
                    return layananCabangRepository.save(lc);
                });
    }

    public String resolveNama(Layanan layanan, Long cabangId) {
        return layananCabangRepository.findByLayananIdAndCabangId(layanan.getId(), cabangId)
                .map(LayananCabang::getNamaOverride)
                .filter(n -> n != null && !n.isBlank())
                .orElse(layanan.getNamaLayanan());
    }

    public BigDecimal resolveHarga(Layanan layanan, Long cabangId) {
        Optional<LayananCabang> lc = layananCabangRepository.findByLayananIdAndCabangId(layanan.getId(), cabangId);
        BigDecimal override = lc.map(LayananCabang::getHargaLayananOverride).orElse(null);
        return override != null ? override : layanan.getHargaLayanan();
    }

    public Integer resolveDurasi(Layanan layanan, Long cabangId) {
        Optional<LayananCabang> lc = layananCabangRepository.findByLayananIdAndCabangId(layanan.getId(), cabangId);
        Integer override = lc.map(LayananCabang::getDurasiOverride).orElse(null);
        return override != null ? override : (layanan.getDurasi() != null ? layanan.getDurasi() : 0);
    }
}
