package com.bengkel.mitra_bengkel.util;

/**
 * ThreadLocal holder untuk override tenant (perusahaan/cabang) khusus SuperAdmin.
 *
 * SuperAdmin tidak punya perusahaanId di JWT, sehingga TenantResolver biasanya
 * melempar BusinessException. Interceptor SuperAdminTenantInterceptor membaca
 * query param ?perusahaanId=X dari request dan menyimpannya di sini agar
 * TenantResolver dapat menggunakannya tanpa mengubah service yang sudah ada.
 *
 * WAJIB dipanggil clear() setelah request selesai (di afterCompletion).
 */
public class SuperAdminTenantOverride {

    private static final ThreadLocal<Long> PERUSAHAAN_ID = new ThreadLocal<>();
    private static final ThreadLocal<Long> CABANG_ID     = new ThreadLocal<>();

    public static void set(Long perusahaanId, Long cabangId) {
        PERUSAHAAN_ID.set(perusahaanId);
        CABANG_ID.set(cabangId);
    }

    public static Long getPerusahaanId() {
        return PERUSAHAAN_ID.get();
    }

    public static Long getCabangId() {
        return CABANG_ID.get();
    }

    public static void clear() {
        PERUSAHAAN_ID.remove();
        CABANG_ID.remove();
    }
}
