package com.bengkel.mitra_bengkel.service.report;

import com.bengkel.mitra_bengkel.entity.report.ReportBase;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * Menggabungkan beberapa snapshot report per-cabang menjadi satu objek konsolidasi
 * se-perusahaan ("Semua Cabang"). Seluruh field numerik dijumlahkan; rata-rata nilai
 * transaksi dihitung ulang dari total agar tetap akurat.
 *
 * Catatan: {@code jumlahPelangganUnik} & {@code jumlahPelangganBaru} dijumlahkan apa adanya
 * antar-cabang sehingga pelanggan yang sama di >1 cabang bisa terhitung lebih dari sekali.
 */
@Service
public class ReportConsolidator {

    /**
     * Jumlahkan semua {@code rows} ke dalam {@code target} (yang sudah diisi
     * perusahaanId / cabangId(null) / periode oleh pemanggil).
     */
    public <T extends ReportBase> T consolidate(List<? extends ReportBase> rows, T target) {
        if (rows == null || rows.isEmpty()) return target;

        for (ReportBase r : rows) {
            target.setPendapatanServis(add(target.getPendapatanServis(), r.getPendapatanServis()));
            target.setPendapatanPenjualan(add(target.getPendapatanPenjualan(), r.getPendapatanPenjualan()));
            target.setPendapatanTotal(add(target.getPendapatanTotal(), r.getPendapatanTotal()));
            target.setHppBarangServis(add(target.getHppBarangServis(), r.getHppBarangServis()));
            target.setHppBarangPenjualan(add(target.getHppBarangPenjualan(), r.getHppBarangPenjualan()));
            target.setHppTotal(add(target.getHppTotal(), r.getHppTotal()));
            target.setRevenueBarangServis(add(target.getRevenueBarangServis(), r.getRevenueBarangServis()));
            target.setRevenueBarangPenjualan(add(target.getRevenueBarangPenjualan(), r.getRevenueBarangPenjualan()));
            target.setTotalLabaBarang(add(target.getTotalLabaBarang(), r.getTotalLabaBarang()));
            target.setTotalLabaJasa(add(target.getTotalLabaJasa(), r.getTotalLabaJasa()));
            target.setLabaKotor(add(target.getLabaKotor(), r.getLabaKotor()));

            target.setJumlahTransaksiServis(addInt(target.getJumlahTransaksiServis(), r.getJumlahTransaksiServis()));
            target.setJumlahTransaksiPenjualan(addInt(target.getJumlahTransaksiPenjualan(), r.getJumlahTransaksiPenjualan()));
            target.setJumlahPelangganUnik(addInt(target.getJumlahPelangganUnik(), r.getJumlahPelangganUnik()));

            target.setTotalDiskon(add(target.getTotalDiskon(), r.getTotalDiskon()));
            target.setTotalPajak(add(target.getTotalPajak(), r.getTotalPajak()));
            target.setTotalFeePlatform(add(target.getTotalFeePlatform(), r.getTotalFeePlatform()));
            target.setTotalRefund(add(target.getTotalRefund(), r.getTotalRefund()));
            target.setTotalRetur(add(target.getTotalRetur(), r.getTotalRetur()));
            target.setTotalPembelian(add(target.getTotalPembelian(), r.getTotalPembelian()));
            target.setPendapatanBersih(add(target.getPendapatanBersih(), r.getPendapatanBersih()));
            target.setArusKasBersih(add(target.getArusKasBersih(), r.getArusKasBersih()));

            target.setJumlahPelangganBaru(addInt(target.getJumlahPelangganBaru(), r.getJumlahPelangganBaru()));
            target.setJumlahTransaksiPembelian(addInt(target.getJumlahTransaksiPembelian(), r.getJumlahTransaksiPembelian()));

            // Hutang antar-cabang berbeda → boleh dijumlahkan (total utang se-perusahaan).
            target.setTotalSisaHutang(add(target.getTotalSisaHutang(), r.getTotalSisaHutang()));
            target.setTotalHutangJatuhTempo(add(target.getTotalHutangJatuhTempo(), r.getTotalHutangJatuhTempo()));
            target.setJumlahPembelianHutang(addInt(target.getJumlahPembelianHutang(), r.getJumlahPembelianHutang()));
        }

        // Rata-rata nilai transaksi dihitung ulang dari total konsolidasi.
        long jumlahTransaksi = (long) target.getJumlahTransaksiServis() + target.getJumlahTransaksiPenjualan();
        BigDecimal rataRata = jumlahTransaksi > 0
                ? target.getPendapatanTotal().divide(BigDecimal.valueOf(jumlahTransaksi), 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;
        target.setRataRataNilaiTransaksi(rataRata);

        return target;
    }

    private static BigDecimal add(BigDecimal a, BigDecimal b) {
        return (a == null ? BigDecimal.ZERO : a).add(b == null ? BigDecimal.ZERO : b);
    }

    private static int addInt(Integer a, Integer b) {
        return (a == null ? 0 : a) + (b == null ? 0 : b);
    }
}
