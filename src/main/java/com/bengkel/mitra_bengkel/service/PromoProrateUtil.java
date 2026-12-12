package com.bengkel.mitra_bengkel.service;

import com.bengkel.mitra_bengkel.constant.PromoTargetType;
import com.bengkel.mitra_bengkel.entity.Promo;
import com.bengkel.mitra_bengkel.entity.PromoTarget;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * Menghitung porsi promo yang menempel pada subset item (retur/refund) secara
 * proporsional terhadap nominal promo asli, sesuai ketentuan jenis/target promo
 * (SERVICE / PRODUCT / ALL_TRANSACTION, dengan/atau tanpa targetId spesifik).
 *
 * <p>Rumus: nominalPromo × (qualifying item yang diretur / qualifying item asli),
 * dibulatkan HALF_UP 2 desimal dan tidak pernah melebihi nominalPromo asli.
 * "Qualifying" = item yang memenuhi target promo — selaras dengan logika
 * {@code PromoService.qualifyingAmount}.
 */
public final class PromoProrateUtil {

    private PromoProrateUtil() {
    }

    /** Satu baris item beserta target & nilainya untuk evaluasi promo. */
    public record QItem(String targetType, Long refId, BigDecimal subtotal) {
    }

    /** Nominal item yang memenuhi target promo. ALL_TRANSACTION = seluruh keranjang. */
    public static BigDecimal qualifyingSum(Promo promo, List<QItem> items) {
        boolean all = promo.getTargets() == null || promo.getTargets().isEmpty()
                || promo.getTargets().stream()
                        .anyMatch(t -> PromoTargetType.ALL_TRANSACTION.equals(t.getTargetType()));
        BigDecimal sum = BigDecimal.ZERO;
        for (QItem it : items) {
            if (all || matchTarget(promo, it)) {
                sum = sum.add(it.subtotal() != null ? it.subtotal() : BigDecimal.ZERO);
            }
        }
        return sum;
    }

    private static boolean matchTarget(Promo promo, QItem it) {
        for (PromoTarget t : promo.getTargets()) {
            if (PromoTargetType.ALL_TRANSACTION.equals(t.getTargetType())) {
                return true;
            }
            if (t.getTargetType() != null && t.getTargetType().equals(it.targetType())
                    && (t.getTargetId() == null || t.getTargetId().equals(it.refId()))) {
                return true;
            }
        }
        return false;
    }

    /**
     * Porsi promo proporsional untuk item yang diretur/direfund.
     *
     * @param promo        promo asli (dengan targets ter-load)
     * @param nominalPromo nominal promo yang diterapkan pada transaksi/penjualan asli
     * @param original     seluruh item asli (penyebut)
     * @param refunded     item yang diretur/direfund (pembilang)
     * @return porsi promo (≥ 0, ≤ nominalPromo)
     */
    public static BigDecimal prorate(Promo promo, BigDecimal nominalPromo,
            List<QItem> original, List<QItem> refunded) {
        if (promo == null || nominalPromo == null || nominalPromo.signum() <= 0) {
            return BigDecimal.ZERO;
        }
        BigDecimal origQ = qualifyingSum(promo, original);
        if (origQ.signum() <= 0) {
            return BigDecimal.ZERO;
        }
        BigDecimal refQ = qualifyingSum(promo, refunded);
        if (refQ.signum() <= 0) {
            return BigDecimal.ZERO;
        }
        BigDecimal portion = nominalPromo.multiply(refQ).divide(origQ, 2, RoundingMode.HALF_UP);
        return portion.min(nominalPromo);
    }
}
