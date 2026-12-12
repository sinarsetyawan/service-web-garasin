package com.bengkel.mitra_bengkel.config;

import com.bengkel.mitra_bengkel.util.JwtContext;
import com.bengkel.mitra_bengkel.util.SuperAdminTenantOverride;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * Interceptor yang memungkinkan SuperAdmin / Owner meng-override konteks tenant per-request.
 *
 * Cara kerja:
 *  1. Frontend mengirim ?perusahaanId=X (dan opsional ?cabangId=Y) pada setiap request
 *     ketika SuperAdmin sedang "melihat sebagai" perusahaan tertentu, ATAU ketika Owner
 *     memilih cabang tertentu lewat "Tampilan Cabang" switcher di Sidebar.
 *  2. Interceptor ini membaca param tersebut dan menyimpannya di ThreadLocal
 *     {@link SuperAdminTenantOverride}:
 *       - SuperAdmin: perusahaanId & cabangId bebas (lintas tenant).
 *       - Owner: HANYA cabangId yang di-override, dan perusahaanId dikunci ke
 *         perusahaan pada JWT sendiri (Owner tidak boleh mengintip tenant lain
 *         meski parameter perusahaanId di request diisi nilai berbeda).
 *  3. {@link com.bengkel.mitra_bengkel.util.TenantResolver} membaca ThreadLocal ini
 *     sebelum fallback ke JWT, sehingga semua service berjalan normal tanpa perubahan.
 *  4. afterCompletion membersihkan ThreadLocal agar tidak bocor ke request berikutnya.
 */
@Component
@Slf4j
public class SuperAdminTenantInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        boolean isSuperAdmin = JwtContext.hasRole("SuperAdmin");
        boolean isOwner = JwtContext.hasRole("Owner");
        if (!isSuperAdmin && !isOwner) {
            return true;
        }

        String rawCabang = request.getParameter("cabangId");
        Long cabangId = parseOrNull(rawCabang);

        if (isOwner) {
            // Owner: kunci perusahaanId ke tenant JWT sendiri, hanya cabangId yang di-override.
            Long ownPerusahaanId = JwtContext.getCurrentPerusahaanId();
            if (ownPerusahaanId != null && cabangId != null) {
                SuperAdminTenantOverride.set(ownPerusahaanId, cabangId);
                log.debug("SuperAdminTenantInterceptor: Owner override cabangId={} (perusahaanId={}) for {}",
                        cabangId, ownPerusahaanId, request.getRequestURI());
            }
            return true;
        }

        String rawPerusahaan = request.getParameter("perusahaanId");
        Long perusahaanId = parseOrNull(rawPerusahaan);

        if (perusahaanId != null) {
            SuperAdminTenantOverride.set(perusahaanId, cabangId);
            log.debug("SuperAdminTenantInterceptor: SuperAdmin override perusahaanId={} cabangId={} for {}",
                    perusahaanId, cabangId, request.getRequestURI());
        }

        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                Object handler, Exception ex) {
        SuperAdminTenantOverride.clear();
    }

    private Long parseOrNull(String value) {
        if (value == null || value.isBlank()) return null;
        try {
            return Long.parseLong(value.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
