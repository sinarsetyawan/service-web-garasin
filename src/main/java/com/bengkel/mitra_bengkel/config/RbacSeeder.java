package com.bengkel.mitra_bengkel.config;

import com.bengkel.mitra_bengkel.entity.Permission;
import com.bengkel.mitra_bengkel.entity.Role;
import com.bengkel.mitra_bengkel.entity.RolePermission;
import com.bengkel.mitra_bengkel.repository.PermissionRepository;
import com.bengkel.mitra_bengkel.repository.RolePermissionRepository;
import com.bengkel.mitra_bengkel.repository.RoleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Component
@Order(50)
@RequiredArgsConstructor
@Slf4j
public class RbacSeeder implements CommandLineRunner {

    private final PermissionRepository permissionRepository;
    private final RoleRepository roleRepository;
    private final RolePermissionRepository rolePermissionRepository;

    private static final Map<String, String> PERMISSIONS = new LinkedHashMap<>();

    static {
        PERMISSIONS.put("MENU_DASHBOARD", "Akses menu Dashboard");

        PERMISSIONS.put("MENU_PELANGGAN", "Akses menu Pelanggan");
        PERMISSIONS.put("PELANGGAN_CREATE", "Membuat data pelanggan");
        PERMISSIONS.put("PELANGGAN_UPDATE", "Mengubah data pelanggan");
        PERMISSIONS.put("PELANGGAN_DELETE", "Menghapus data pelanggan");

        PERMISSIONS.put("MENU_LAYANAN", "Akses menu Layanan");
        PERMISSIONS.put("MENU_MASTER_LAYANAN", "Akses submenu Layanan - Master Layanan");
        PERMISSIONS.put("LAYANAN_CREATE", "Membuat layanan");
        PERMISSIONS.put("LAYANAN_UPDATE", "Mengubah layanan");
        PERMISSIONS.put("LAYANAN_DELETE", "Menghapus layanan");

        PERMISSIONS.put("MENU_BARANG_DATA", "Akses submenu Barang - Data Barang");
        PERMISSIONS.put("MENU_MASTER_BARANG", "Akses submenu Barang - Master Barang");
        PERMISSIONS.put("MENU_BARANG_STOK_LOG", "Akses submenu Barang - Stok Log");
        PERMISSIONS.put("BARANG_CREATE", "Membuat barang");
        PERMISSIONS.put("BARANG_UPDATE", "Mengubah barang");
        PERMISSIONS.put("BARANG_DELETE", "Menghapus barang");

        PERMISSIONS.put("MENU_TRANSAKSI_SERVICE", "Akses submenu Transaksi - Service");
        PERMISSIONS.put("MENU_TRANSAKSI_PENJUALAN", "Akses submenu Transaksi - Penjualan");
        PERMISSIONS.put("MENU_TRANSAKSI_PEMBELIAN", "Akses submenu Transaksi - Pembelian");
        PERMISSIONS.put("MENU_TRANSAKSI_BARANG", "Akses submenu Transaksi - Barang");
        PERMISSIONS.put("TRANSAKSI_CREATE", "Membuat transaksi");
        PERMISSIONS.put("TRANSAKSI_UPDATE", "Mengubah transaksi");
        PERMISSIONS.put("TRANSAKSI_DELETE", "Menghapus transaksi");
        PERMISSIONS.put("TRANSAKSI_STATUS_UPDATE", "Mengubah status pengerjaan & keterangan servis (mekanik)");

        PERMISSIONS.put("MENU_PENGEMBALIAN_RETUR", "Akses submenu Pengembalian - Retur Barang");
        PERMISSIONS.put("MENU_PENGEMBALIAN_REFUND", "Akses submenu Pengembalian - Refund Service");
        PERMISSIONS.put("RETUR_CREATE", "Membuat retur barang");
        PERMISSIONS.put("REFUND_CREATE", "Membuat refund service");

        PERMISSIONS.put("MENU_MASTER_KATEGORI", "Akses submenu Master - Kategori Barang");
        PERMISSIONS.put("MENU_MASTER_KENDARAAN", "Akses submenu Master - Daftar Kendaraan");
        PERMISSIONS.put("MENU_MASTER_PARAMETER", "Akses submenu Master - Parameter");
        PERMISSIONS.put("MENU_MASTER_LOKET", "Akses submenu Master - Loket");
        PERMISSIONS.put("MASTER_CREATE", "Membuat data master");
        PERMISSIONS.put("MASTER_UPDATE", "Mengubah data master");
        PERMISSIONS.put("MASTER_DELETE", "Menghapus data master");

        PERMISSIONS.put("MENU_MASTER_PAJAK", "Akses submenu Master - Pajak");
        PERMISSIONS.put("PAJAK_CREATE", "Membuat data pajak");
        PERMISSIONS.put("PAJAK_UPDATE", "Mengubah data pajak");

        PERMISSIONS.put("MENU_JADWAL_OPERASIONAL", "Akses submenu Jadwal - Operasional");
        PERMISSIONS.put("MENU_JADWAL_LIBUR", "Akses submenu Jadwal - Libur");
        PERMISSIONS.put("JADWAL_CREATE", "Membuat jadwal");
        PERMISSIONS.put("JADWAL_UPDATE", "Mengubah jadwal");
        PERMISSIONS.put("JADWAL_DELETE", "Menghapus jadwal");

        PERMISSIONS.put("MENU_SUPPLIER", "Akses menu Supplier");
        PERMISSIONS.put("SUPPLIER_CREATE", "Membuat supplier");
        PERMISSIONS.put("SUPPLIER_UPDATE", "Mengubah supplier");
        PERMISSIONS.put("SUPPLIER_DELETE", "Menghapus supplier");
        PERMISSIONS.put("MENU_SUPPLIER_HUTANG", "Akses submenu Supplier - Hutang");
        PERMISSIONS.put("SUPPLIER_HUTANG_CANCEL", "Membatalkan angsuran / cicilan pembelian");

        PERMISSIONS.put("MENU_ANTRIAN", "Akses menu Antrian");
        PERMISSIONS.put("ANTRIAN_CREATE", "Membuat antrian");
        PERMISSIONS.put("ANTRIAN_UPDATE", "Mengubah antrian");
        PERMISSIONS.put("ANTRIAN_DELETE", "Menghapus antrian");

        PERMISSIONS.put("MENU_BOOKING", "Akses menu Booking");
        PERMISSIONS.put("BOOKING_CREATE", "Membuat booking");
        PERMISSIONS.put("BOOKING_UPDATE", "Mengubah booking");
        PERMISSIONS.put("BOOKING_DELETE", "Menghapus booking");

        PERMISSIONS.put("MENU_PROMO", "Akses menu Promo");
        PERMISSIONS.put("PROMO_CREATE", "Membuat promo");
        PERMISSIONS.put("PROMO_UPDATE", "Mengubah promo");
        PERMISSIONS.put("PROMO_DELETE", "Menghapus promo");
        PERMISSIONS.put("PROMO_PUBLISH", "Publikasi promo & kirim notifikasi");

        PERMISSIONS.put("MENU_FEEDBACK", "Akses menu Feedback");
        PERMISSIONS.put("FEEDBACK_UPDATE", "Mengubah status & membalas feedback");
        PERMISSIONS.put("FEEDBACK_DELETE", "Menghapus feedback");

        PERMISSIONS.put("MENU_TAGIHAN_PLATFORM", "Akses menu Tagihan Platform");

        PERMISSIONS.put("MENU_CABANG", "Akses menu Cabang");
        PERMISSIONS.put("CABANG_CREATE", "Membuat cabang");
        PERMISSIONS.put("CABANG_UPDATE", "Mengubah cabang");
        PERMISSIONS.put("CABANG_DELETE", "Menghapus cabang");

        PERMISSIONS.put("MENU_PERUSAHAAN", "Akses menu Perusahaan");
        PERMISSIONS.put("PERUSAHAAN_UPDATE", "Mengubah data perusahaan");

        PERMISSIONS.put("MENU_USER_CABANG", "Akses submenu Management User - Cabang");
        PERMISSIONS.put("USER_CREATE", "Membuat user");
        PERMISSIONS.put("USER_UPDATE", "Mengubah user");
        PERMISSIONS.put("USER_DELETE", "Menghapus user");

        PERMISSIONS.put("MENU_ROLE", "Akses menu Role & Permission");
        PERMISSIONS.put("ROLE_CREATE", "Membuat role");
        PERMISSIONS.put("ROLE_UPDATE", "Mengubah role");
        PERMISSIONS.put("ROLE_DELETE", "Menghapus role");

        PERMISSIONS.put("MENU_PROFILE", "Akses menu Profile & Pengaturan");

        PERMISSIONS.put("MENU_REPORT_DAILY", "Akses submenu Report - Laporan Harian");
        PERMISSIONS.put("MENU_REPORT_MONTHLY", "Akses submenu Report - Laporan Bulanan");
        PERMISSIONS.put("MENU_REPORT_YEARLY", "Akses submenu Report - Laporan Tahunan");
        
        PERMISSIONS.put("MENU_KUOTA_BOOKING", "Akses menu Kuota Booking");
        PERMISSIONS.put("KUOTA_BOOKING_CREATE", "Membuat kuota booking");
        PERMISSIONS.put("KUOTA_BOOKING_UPDATE", "Mengubah kuota booking");

        PERMISSIONS.put("MENU_REPORT_GRAFIK", "Akses submenu Report - Grafik");

        PERMISSIONS.put("MENU_PERFORMA", "Akses menu Performa (mekanik / kasir / gudang)");
        PERMISSIONS.put("MENU_REPORT_FEEDBACK", "Akses submenu Report - Feedback");

        PERMISSIONS.put("USER_LINTAS_PERUSAHAAN", "Akses user lintas perusahaan");

        // ─── Kas & Bank / Payment Engine ─────────────────────────────────────
        PERMISSIONS.put("MENU_KAS_BANK", "Akses menu Kas & Bank");
        PERMISSIONS.put("MENU_MASTER_KAS_BANK", "Akses submenu Kas & Bank - Master Kas & Bank");
        PERMISSIONS.put("MENU_MASTER_KATEGORI_KAS", "Akses submenu Kas & Bank - Kategori Kas");
        PERMISSIONS.put("AKUN_KAS_CREATE", "Membuat akun kas/bank");
        PERMISSIONS.put("AKUN_KAS_UPDATE", "Mengubah akun kas/bank");
        PERMISSIONS.put("AKUN_KAS_DELETE", "Menghapus akun kas/bank");
        PERMISSIONS.put("KATEGORI_KAS_CREATE", "Membuat kategori kas");
        PERMISSIONS.put("KATEGORI_KAS_UPDATE", "Mengubah kategori kas");
        PERMISSIONS.put("KATEGORI_KAS_DELETE", "Menghapus kategori kas");
        PERMISSIONS.put("KAS_MASUK_CREATE", "Input kas masuk manual");
        PERMISSIONS.put("KAS_KELUAR_CREATE", "Input kas keluar manual");
        PERMISSIONS.put("MUTASI_KAS_VIEW", "Melihat mutasi & arus kas");
        PERMISSIONS.put("PEMBAYARAN_VOID", "Membatalkan pembayaran");

    }

    // Permission level-platform — hanya SuperAdmin. Dicabut dari role tenant
    // (Admin/Owner/Kasir/Gudang) setiap startup karena seed bersifat add-only.
    private static final Set<String> PLATFORM_ONLY_PERMISSIONS = Set.of(
            "MENU_PERUSAHAAN", "USER_LINTAS_PERUSAHAAN");

    // Permission yang tidak boleh dimiliki Admin (tetap ada untuk Owner/SuperAdmin).
    // Dicabut dari Admin setiap startup karena seed bersifat add-only.
    // MENU_ROLE + CRUD role: pengelolaan role hanya untuk Owner/SuperAdmin.
    private static final Set<String> ADMIN_EXCLUDED_PERMISSIONS = Set.of(
            "MENU_MASTER_PARAMETER",
            "MENU_ROLE", "ROLE_CREATE", "ROLE_UPDATE", "ROLE_DELETE");

    // Permission Kasir lama yang dicabut saat penyempitan cakupan (seed add-only).
    private static final Set<String> KASIR_REVOKED_PERMISSIONS = Set.of(
            "MENU_TRANSAKSI_BARANG",
            "MENU_ANTRIAN", "ANTRIAN_CREATE", "ANTRIAN_UPDATE",
            "MENU_KUOTA_BOOKING", "KUOTA_BOOKING_CREATE", "KUOTA_BOOKING_UPDATE",
            "MENU_MASTER_KAS_BANK", "MENU_MASTER_KATEGORI_KAS",
            "MENU_PERFORMA");

    // Permission Gudang lama yang dicabut (Loket = front-desk, bukan gudang).
    private static final Set<String> GUDANG_REVOKED_PERMISSIONS = Set.of("MENU_MASTER_LOKET");

    /** Semua permission tenant, minus platform-only dan set exclude opsional (mis. ADMIN_EXCLUDED untuk Admin). */
    private static Set<String> tenantPermissionsExcluding(Set<String> exclude) {
        return PERMISSIONS.keySet().stream()
                .filter(c -> !PLATFORM_ONLY_PERMISSIONS.contains(c) && !exclude.contains(c))
                .collect(Collectors.toSet());
    }

    @Override
    @Transactional
    public void run(String... args) {
        seedPermissions();
        seedRoleWithPermissions("Admin", "Akses penuh fitur tenant",
                tenantPermissionsExcluding(ADMIN_EXCLUDED_PERMISSIONS));
        seedRoleWithPermissions("Owner", "Pemilik tenant — akses penuh fitur perusahaan + kelola role & admin cabang",
                tenantPermissionsExcluding(Set.of()));
        seedRoleWithPermissions("Kasir", "Operasional kasir: transaksi & pengembalian", Set.of(
                "MENU_DASHBOARD",
                "MENU_PELANGGAN", "PELANGGAN_CREATE", "PELANGGAN_UPDATE",
                "MENU_TRANSAKSI_SERVICE", "MENU_TRANSAKSI_PENJUALAN",
                "TRANSAKSI_CREATE", "TRANSAKSI_UPDATE",
                "MENU_PENGEMBALIAN_RETUR", "RETUR_CREATE",
                "MENU_PENGEMBALIAN_REFUND", "REFUND_CREATE",
                "MENU_KAS_BANK", "KAS_MASUK_CREATE", "KAS_KELUAR_CREATE", "MUTASI_KAS_VIEW"));
        seedRoleWithPermissions("Gudang", "Manajemen stok, pembelian & supplier", Set.of(
                "MENU_DASHBOARD",
                "MENU_BARANG_DATA", "MENU_MASTER_BARANG", "MENU_BARANG_STOK_LOG", "MENU_TRANSAKSI_BARANG",
                "BARANG_CREATE", "BARANG_UPDATE", "BARANG_DELETE",
                "MENU_TRANSAKSI_PEMBELIAN", "TRANSAKSI_CREATE", "TRANSAKSI_UPDATE",
                "MENU_SUPPLIER", "SUPPLIER_CREATE", "SUPPLIER_UPDATE", "SUPPLIER_DELETE",
                "MENU_SUPPLIER_HUTANG", "SUPPLIER_HUTANG_CANCEL",
                "MENU_MASTER_KATEGORI", "MENU_MASTER_KENDARAAN", "MASTER_CREATE", "MASTER_UPDATE",
                "MENU_PERFORMA"));
        seedRoleWithPermissions("Mekanik", "Mekanik: dashboard, performa & update status servis", Set.of(
                "MENU_DASHBOARD", "MENU_PERFORMA", "MENU_PROFILE",
                "MENU_TRANSAKSI_SERVICE", "TRANSAKSI_STATUS_UPDATE"));
        seedRoleWithPermissions("SuperAdmin", "Pemilik platform, akses penuh lintas-tenant", PERMISSIONS.keySet());

        for (String roleName : List.of("Admin", "Owner", "Kasir", "Gudang")) {
            revokePermissions(roleName, PLATFORM_ONLY_PERMISSIONS);
        }
        revokePermissions("Admin", ADMIN_EXCLUDED_PERMISSIONS);
        revokePermissions("Kasir", KASIR_REVOKED_PERMISSIONS);
        revokePermissions("Gudang", GUDANG_REVOKED_PERMISSIONS);

        cleanupDeprecatedPermissions();
        syncMasterLayananPermission();
    }

    /** Grant MENU_MASTER_LAYANAN ke role yang sudah punya MENU_LAYANAN (backward compat). */
    private void syncMasterLayananPermission() {
        Permission masterLayanan = permissionRepository.findByCode("MENU_MASTER_LAYANAN").orElse(null);
        Permission menuLayanan = permissionRepository.findByCode("MENU_LAYANAN").orElse(null);
        if (masterLayanan == null || menuLayanan == null) {
            return;
        }
        List<RolePermission> holders = rolePermissionRepository.findByPermissionId(menuLayanan.getId());
        int added = 0;
        for (RolePermission rp : holders) {
            Role role = rp.getRole();
            boolean alreadyHas = rolePermissionRepository.findByRoleId(role.getId()).stream()
                    .anyMatch(x -> masterLayanan.getId().equals(x.getPermission().getId()));
            if (!alreadyHas) {
                rolePermissionRepository.save(RolePermission.builder().role(role).permission(masterLayanan).build());
                added++;
            }
        }
        if (added > 0) {
            log.info("RbacSeeder: assign MENU_MASTER_LAYANAN ke {} role yang punya MENU_LAYANAN", added);
        }
    }

    /** Cabut mapping permission tertentu dari sebuah role (idempoten). */
    private void revokePermissions(String roleName, Set<String> codes) {
        Role role = roleRepository.findByName(roleName).orElse(null);
        if (role == null) {
            return;
        }
        List<RolePermission> toRemove = rolePermissionRepository.findByRoleId(role.getId()).stream()
                .filter(rp -> codes.contains(rp.getPermission().getCode()))
                .collect(Collectors.toList());
        if (toRemove.isEmpty()) {
            return;
        }
        rolePermissionRepository.deleteAll(toRemove);
        log.info("RbacSeeder: revoke {} permission platform dari role '{}'", toRemove.size(), roleName);
    }

    /**
     * Permission "payung" lama yang sudah dipecah menjadi izin per-submenu granular.
     * Dihapus agar tidak menjadi checkbox mati di UI Role. seedPermissions() hanya
     * meng-insert, jadi penghapusan row lama harus dilakukan eksplisit di sini.
     */
    private static final List<String> DEPRECATED_PERMISSIONS = List.of(
            "MENU_BARANG", "MENU_TRANSAKSI", "MENU_PENGEMBALIAN",
          "MENU_REPORT", "MENU_JADWAL", "MENU_USER",
            // Halaman/CRUD mekanik lama dihapus — mekanik kini user ber-role Mekanik
            // yang dikelola lewat menu User Cabang (MENU_USER_CABANG).
            "MENU_MEKANIK", "MEKANIK_CREATE", "MEKANIK_UPDATE", "MEKANIK_DELETE",
            // Menu User Admin/Owner lama — kini digabung ke MENU_USER_CABANG (filter di backend).
            "MENU_USER_ADMIN", "MENU_USER_OWNER",
            // Permission orphan (tak dipakai FE/BE) — dibersihkan agar tidak jadi checkbox mati.
            "PAJAK_DELETE", "PROFILE_CREATE", "PROFILE_UPDATE",
            "SUPPLIER_HUTANG_CREATE", "SUPPLIER_HUTANG_UPDATE", "SUPPLIER_HUTANG_DELETE");

    private void cleanupDeprecatedPermissions() {
        int removed = 0;
        for (String code : DEPRECATED_PERMISSIONS) {
            var permOpt = permissionRepository.findByCode(code);
            if (permOpt.isPresent()) {
                Long permId = permOpt.get().getId();
                rolePermissionRepository.deleteByPermissionId(permId);
                permissionRepository.deleteById(permId);
                removed++;
            }
        }
        if (removed > 0) {
            log.info("RbacSeeder: {} permission payung lama dihapus (digantikan izin per-submenu)", removed);
        }
    }

    private void seedPermissions() {
        int inserted = 0;
        for (Map.Entry<String, String> entry : PERMISSIONS.entrySet()) {
            if (permissionRepository.findByCode(entry.getKey()).isEmpty()) {
                permissionRepository.save(Permission.builder()
                        .code(entry.getKey())
                        .description(entry.getValue())
                        .build());
                inserted++;
            }
        }
        if (inserted > 0) {
            log.info("RbacSeeder: {} permission baru ditambahkan", inserted);
        }
    }

    private void seedRoleWithPermissions(String name, String description, Set<String> codes) {
        Role role = roleRepository.findByName(name).orElseGet(() -> {
            Role r = roleRepository.save(Role.builder().name(name).description(description).build());
            log.info("RbacSeeder: role '{}' ditambahkan", name);
            return r;
        });

        List<RolePermission> existing = rolePermissionRepository.findByRoleId(role.getId());
        java.util.Set<Long> existingPermIds = existing.stream()
                .map(rp -> rp.getPermission().getId())
                .collect(Collectors.toSet());

        List<Permission> targetPermissions = permissionRepository.findAll().stream()
                .filter(p -> codes.contains(p.getCode()))
                .collect(Collectors.toList());

        List<RolePermission> newMappings = targetPermissions.stream()
                .filter(p -> !existingPermIds.contains(p.getId()))
                .map(p -> RolePermission.builder().role(role).permission(p).build())
                .collect(Collectors.toList());

        if (newMappings.isEmpty()) {
            return;
        }

        rolePermissionRepository.saveAll(newMappings);
        log.info("RbacSeeder: assign {} permission baru ke role '{}'", newMappings.size(), name);
    }
}
