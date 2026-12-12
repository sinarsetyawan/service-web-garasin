package com.bengkel.mitra_bengkel.service;

import com.bengkel.mitra_bengkel.entity.NomorTransaksi;
import com.bengkel.mitra_bengkel.repository.NomorTransaksiRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

@Service
@RequiredArgsConstructor
public class NomorTransaksiService {

        private final NomorTransaksiRepository repository;

        @Transactional
        public String generateKode(
                        Long perusahaanId,
                        Long cabangId,
                        String tipeTransaksi,
                        String kodeCabang) {

                String periode = LocalDate.now().format(DateTimeFormatter.ofPattern("yyMMdd"));

                NomorTransaksi nomor = repository
                                .findByPerusahaanIdAndCabangIdAndTipeTransaksiAndPeriode(
                                                perusahaanId,
                                                cabangId,
                                                tipeTransaksi,
                                                periode)
                                .orElseGet(() -> {

                                        NomorTransaksi newNomor = new NomorTransaksi();
                                        newNomor.setPerusahaanId(perusahaanId);
                                        newNomor.setCabangId(cabangId);
                                        newNomor.setTipeTransaksi(tipeTransaksi);
                                        newNomor.setPeriode(periode);
                                        newNomor.setNomorTerakhir(0);

                                        return repository.save(newNomor);
                                });

                nomor.setNomorTerakhir(nomor.getNomorTerakhir() + 1);

                repository.save(nomor);

                String running = String.format("%03d", nomor.getNomorTerakhir());

                return tipeTransaksi + "/" +
                                kodeCabang + "/" +
                                periode + "/" +
                                running;
        }

        @Transactional
        public String generateAntrian(
                        Long perusahaanId,
                        Long cabangId,
                        String tipeTransaksi,
                        String kodeCabang) {

                String periode = LocalDate.now().format(DateTimeFormatter.ofPattern("yyMMdd"));

                NomorTransaksi nomor = repository
                                .findByPerusahaanIdAndCabangIdAndTipeTransaksiAndPeriode(
                                                perusahaanId,
                                                cabangId,
                                                tipeTransaksi,
                                                periode)
                                .orElseGet(() -> {

                                        NomorTransaksi newNomor = new NomorTransaksi();
                                        newNomor.setPerusahaanId(perusahaanId);
                                        newNomor.setCabangId(cabangId);
                                        newNomor.setTipeTransaksi(tipeTransaksi);
                                        newNomor.setPeriode(periode);
                                        newNomor.setNomorTerakhir(0);

                                        return repository.save(newNomor);
                                });

                nomor.setNomorTerakhir(nomor.getNomorTerakhir() + 1);

                repository.save(nomor);

                String running = String.format("%03d", nomor.getNomorTerakhir());

                return "A" + kodeCabang + "-" + running;
        }

        /**
         * Generate kode booking compact: BK + yyMMdd + NN (2 digit seq per cabang per hari).
         * Contoh: BK26080101
         */
        @Transactional
        public String generateKodeBooking(Long perusahaanId, Long cabangId, LocalDate tanggalBooking) {
                if (tanggalBooking == null) {
                        tanggalBooking = LocalDate.now();
                }
                String periode = tanggalBooking.format(DateTimeFormatter.ofPattern("yyMMdd"));

                NomorTransaksi nomor = repository
                                .findByPerusahaanIdAndCabangIdAndTipeTransaksiAndPeriode(
                                                perusahaanId,
                                                cabangId,
                                                "BK",
                                                periode)
                                .orElseGet(() -> {
                                        NomorTransaksi newNomor = new NomorTransaksi();
                                        newNomor.setPerusahaanId(perusahaanId);
                                        newNomor.setCabangId(cabangId);
                                        newNomor.setTipeTransaksi("BK");
                                        newNomor.setPeriode(periode);
                                        newNomor.setNomorTerakhir(0);
                                        return repository.save(newNomor);
                                });

                nomor.setNomorTerakhir(nomor.getNomorTerakhir() + 1);
                repository.save(nomor);

                return "BK" + periode + String.format("%02d", nomor.getNomorTerakhir());
        }
}