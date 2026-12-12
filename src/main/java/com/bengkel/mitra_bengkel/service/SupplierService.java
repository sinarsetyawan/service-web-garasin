package com.bengkel.mitra_bengkel.service;

import com.bengkel.mitra_bengkel.util.PaginationUtil;
import com.bengkel.mitra_bengkel.util.SupplierCodeUtil;
import com.bengkel.mitra_bengkel.entity.Cabang;
import com.bengkel.mitra_bengkel.entity.Perusahaan;
import com.bengkel.mitra_bengkel.entity.Supplier;
import com.bengkel.mitra_bengkel.exception.BusinessException;
import com.bengkel.mitra_bengkel.repository.CabangRepository;
import com.bengkel.mitra_bengkel.repository.PembelianRepository;
import com.bengkel.mitra_bengkel.repository.SupplierRepository;
import com.bengkel.mitra_bengkel.dto.supplier.CreateSupplierRequest;
import com.bengkel.mitra_bengkel.dto.supplier.SupplierResponse;
import com.bengkel.mitra_bengkel.dto.supplier.UpdateSupplierRequest;
import com.bengkel.mitra_bengkel.dto.common.PaginationResponse;
import com.bengkel.mitra_bengkel.exception.ResourceNotFoundException;
import com.bengkel.mitra_bengkel.util.JwtContext;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
public class SupplierService {

    private static final Logger log = LoggerFactory.getLogger(SupplierService.class);
    private final SupplierRepository supplierRepository;
    private final PembelianRepository pembelianRepository;
    private final CabangRepository cabangRepository;

    public PaginationResponse<SupplierResponse> getAllSupplierWithPagination(int page, int perPage,
            String search, String status, Long perusahaanId, String startDateStr, String endDateStr) {
        log.info("Mengambil supplier with pagination - page: {}, perPage: {}, search: {}, status: {}, startDate: {}, endDate: {}",
                page, perPage, search, status, startDateStr, endDateStr);

        LocalDateTime startDate = (startDateStr != null && !startDateStr.isBlank())
                ? LocalDate.parse(startDateStr).atStartOfDay()
                : null;
        LocalDateTime endDate = (endDateStr != null && !endDateStr.isBlank())
                ? LocalDate.parse(endDateStr).atTime(23, 59, 59)
                : null;

        Pageable pageable = PageRequest.of(page - 1, PaginationUtil.clampLimit(perPage), Sort.by("createdAt").descending());
        Page<Supplier> supplierPage;

        if (search != null && !search.trim().isEmpty()) {
            supplierPage = supplierRepository.searchByKeywordAndTenantAndStatus(search, perusahaanId, status,
                    startDate, endDate, pageable);
        } else {
            supplierPage = supplierRepository.findAllByPerusahaanIdAndStatus(perusahaanId, status,
                    startDate, endDate, pageable);
        }

        List<SupplierResponse> data = supplierPage.getContent().stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());

        PaginationResponse<SupplierResponse> response = PaginationResponse.<SupplierResponse>builder()
                .data(data)
                .currentPage(page)
                .perPage(perPage)
                .totalItems(supplierPage.getTotalElements())
                .totalPages(supplierPage.getTotalPages())
                .hasNext(supplierPage.hasNext())
                .hasPrevious(supplierPage.hasPrevious())
                .build();

        log.info("Berhasil mengambil {} supplier dari total {} supplier", data.size(),
                supplierPage.getTotalElements());
        return response;
    }

    public SupplierResponse saveSupplier(CreateSupplierRequest request, Long perusahaanId, Long cabangId) {
        log.info("Menyimpan supplier baru dengan nama: {}", request.getNamaSupplier());

        Supplier supplier = new Supplier();
        supplier.setNamaSupplier(request.getNamaSupplier());
        supplier.setNoHp(request.getNoHp());
        supplier.setEmail(request.getEmail());
        supplier.setAlamat(request.getAlamat());
        supplier.setNamaKontak(request.getNamaKontak());
        supplier.setStatus("1");

        Long userId = JwtContext.getCurrentUserId();
        supplier.setCreatedBy(userId);

        Perusahaan perusahaan = new Perusahaan();
        perusahaan.setId(perusahaanId);
        supplier.setPerusahaan(perusahaan);

        assignKodeSupplier(supplier, perusahaanId, cabangId);

        Supplier savedSupplier;
        try {
            savedSupplier = supplierRepository.saveAndFlush(supplier);
        } catch (DataIntegrityViolationException e) {
            // Sequence dihitung dengan MAX+1 (pola sama dengan CabangService), jadi dua
            // request bersamaan pada cabang yang sama bisa memperebutkan nomor yang sama.
            // Index unik ux_supplier_kode_per_perusahaan yang menolaknya. Retry di sini
            // tidak mungkin: transaksi sudah ditandai rollback-only oleh Postgres, jadi
            // kegagalan diteruskan sebagai pesan yang bisa ditindaklanjuti user.
            log.warn("Kode supplier bentrok untuk perusahaanId {} cabangId {}: {}", perusahaanId, cabangId,
                    e.getMessage());
            throw new BusinessException("Kode supplier bentrok karena ada pendaftaran bersamaan. Silakan coba lagi.");
        }

        log.info("Berhasil menyimpan supplier dengan ID: {} dan kode: {}", savedSupplier.getId(),
                savedSupplier.getKodeSupplier());
        return mapToResponse(savedSupplier);
    }

    /**
     * Menetapkan nomor urut dan kode supplier ({@code <2 digit nomor cabang><3 digit
     * sequence>}, mis. {@code 01001}). Sequence dihitung per cabang. Bila user tidak
     * punya cabang aktif, supplier disimpan tanpa cabang dan memakai prefix "00".
     */
    private void assignKodeSupplier(Supplier supplier, Long perusahaanId, Long cabangId) {
        Integer nomorUrutCabang = null;
        Integer maxUrut;

        if (cabangId != null) {
            Cabang cabang = cabangRepository.findById(cabangId).orElse(null);
            if (cabang != null) {
                supplier.setCabang(cabang);
                nomorUrutCabang = cabang.getNomorUrut();
            }
            maxUrut = supplierRepository.findMaxNomorUrutByPerusahaanIdAndCabangId(perusahaanId, cabangId);
        } else {
            maxUrut = supplierRepository.findMaxNomorUrutByPerusahaanIdAndCabangIsNull(perusahaanId);
        }

        int next = (maxUrut == null) ? 1 : maxUrut + 1;
        supplier.setNomorUrut(next);
        supplier.setKodeSupplier(SupplierCodeUtil.generateKodeSupplier(nomorUrutCabang, next));
    }

    public SupplierResponse updateSupplier(Long id, UpdateSupplierRequest request, Long perusahaanId) {
        log.info("Mengupdate supplier dengan ID: {}", id);

        Supplier supplier = supplierRepository.findByIdAndPerusahaanId(id, perusahaanId)
                .orElseThrow(() -> new ResourceNotFoundException("Supplier tidak ditemukan"));

        supplier.setNamaSupplier(request.getNamaSupplier());
        supplier.setNoHp(request.getNoHp());
        supplier.setEmail(request.getEmail());
        supplier.setAlamat(request.getAlamat());
        supplier.setNamaKontak(request.getNamaKontak());

        if (request.getStatus() != null) {
            supplier.setStatus(request.getStatus());
        }

        Long userId = JwtContext.getCurrentUserId();
        supplier.setUpdatedBy(userId);

        Supplier updatedSupplier = supplierRepository.save(supplier);
        log.info("Berhasil mengupdate supplier dengan ID: {}", id);
        return mapToResponse(updatedSupplier);
    }

    public Boolean deleteSupplier(Long id, Long perusahaanId) {
        log.info("Menghapus supplier dengan ID: {}", id);

        Supplier supplier = supplierRepository.findByIdAndPerusahaanId(id, perusahaanId)
                .orElseThrow(() -> new ResourceNotFoundException("Supplier tidak ditemukan"));

        long pembelianCount = pembelianRepository.countBySupplierId(id);

        if (pembelianCount == 0) {
            supplierRepository.delete(supplier);
            log.info("Berhasil menghapus permanen supplier dengan ID: {}", id);
        } else {
            supplier.setStatus("0");
            supplierRepository.save(supplier);
            log.info(
                    "Berhasil melakukan soft-delete (status = 0) supplier dengan ID: {} karena sudah memiliki transaksi pembelian",
                    id);
        }

        return true;
    }

    private SupplierResponse mapToResponse(Supplier supplier) {
        return SupplierResponse.builder()
                .id(supplier.getId())
                .kodeSupplier(supplier.getKodeSupplier())
                .namaSupplier(supplier.getNamaSupplier())
                .noHp(supplier.getNoHp())
                .email(supplier.getEmail())
                .alamat(supplier.getAlamat())
                .namaKontak(supplier.getNamaKontak())
                .status(supplier.getStatus())
                .createdAt(supplier.getCreatedAt())
                .updatedAt(supplier.getUpdatedAt())
                .build();
    }
}
