package com.bengkel.mitra_bengkel.service;

import com.bengkel.mitra_bengkel.util.PaginationUtil;
import com.bengkel.mitra_bengkel.dto.common.PaginationResponse;
import com.bengkel.mitra_bengkel.dto.userperusahaan.CreateUserPerusahaanRequest;
import com.bengkel.mitra_bengkel.dto.userperusahaan.UpdateUserPerusahaanRequest;
import com.bengkel.mitra_bengkel.dto.userperusahaan.UserPerusahaanResponse;
import com.bengkel.mitra_bengkel.entity.Cabang;
import com.bengkel.mitra_bengkel.entity.Perusahaan;
import com.bengkel.mitra_bengkel.entity.Role;
import com.bengkel.mitra_bengkel.entity.User;
import com.bengkel.mitra_bengkel.entity.UserPerusahaan;
import com.bengkel.mitra_bengkel.exception.BusinessException;
import com.bengkel.mitra_bengkel.exception.ResourceNotFoundException;
import com.bengkel.mitra_bengkel.repository.CabangRepository;
import com.bengkel.mitra_bengkel.repository.PerusahaanRepository;
import com.bengkel.mitra_bengkel.repository.RoleRepository;
import com.bengkel.mitra_bengkel.repository.UserPerusahaanRepository;
import com.bengkel.mitra_bengkel.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
public class UserPerusahaanService {

    private static final Logger log = LoggerFactory.getLogger(UserPerusahaanService.class);

    private final UserPerusahaanRepository userPerusahaanRepository;
    private final UserRepository userRepository;
    private final PerusahaanRepository perusahaanRepository;
    private final CabangRepository cabangRepository;
    private final RoleRepository roleRepository;

    @Transactional(readOnly = true)
    public PaginationResponse<UserPerusahaanResponse> getAll(int page, int perPage, String search,
            String status, Long roleId, Long cabangId, Long perusahaanId) {

        Pageable pageable = PageRequest.of(page - 1, PaginationUtil.clampLimit(perPage), Sort.by("id").descending());
        String searchLike = (search != null && !search.trim().isEmpty()) ? "%" + search.trim() + "%" : null;

        Page<UserPerusahaan> result = userPerusahaanRepository.findAllWithFilter(
                perusahaanId, cabangId, roleId, status, searchLike, null, pageable);

        List<UserPerusahaanResponse> data = result.getContent().stream()
                .map(this::toResponse)
                .collect(Collectors.toList());

        return PaginationResponse.<UserPerusahaanResponse>builder()
                .data(data)
                .currentPage(page)
                .perPage(perPage)
                .totalItems(result.getTotalElements())
                .totalPages(result.getTotalPages())
                .hasNext(result.hasNext())
                .hasPrevious(result.hasPrevious())
                .build();
    }

    @Transactional(readOnly = true)
    public UserPerusahaanResponse getById(Long id) {
        UserPerusahaan up = userPerusahaanRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Keanggotaan tidak ditemukan"));
        return toResponse(up);
    }

    public UserPerusahaanResponse create(CreateUserPerusahaanRequest request) {
        log.info("Membuat keanggotaan - userId: {}, perusahaanId: {}", request.getUserId(), request.getPerusahaanId());

        User user = userRepository.findById(request.getUserId())
                .orElseThrow(() -> new ResourceNotFoundException("User tidak ditemukan"));

        Role role = roleRepository.findById(request.getRoleId())
                .orElseThrow(() -> new ResourceNotFoundException("Role tidak ditemukan"));

        // Cek duplikat (unique constraint user_id + perusahaan_id)
        userPerusahaanRepository.findByUserIdAndPerusahaanId(request.getUserId(), request.getPerusahaanId())
                .ifPresent(existing -> {
                    throw new BusinessException("User sudah terdaftar pada perusahaan ini");
                });

        Perusahaan perusahaan = resolvePerusahaan(request.getPerusahaanId());
        Cabang cabang = resolveCabang(request.getCabangId());

        String status = (request.getStatus() != null && !request.getStatus().isBlank()) ? request.getStatus() : "1";

        UserPerusahaan up = UserPerusahaan.builder()
                .user(user)
                .perusahaan(perusahaan)
                .cabang(cabang)
                .role(role)
                .status(status)
                .joinedAt(LocalDateTime.now())
                .leftAt("0".equals(status) ? LocalDateTime.now() : null)
                .build();

        UserPerusahaan saved = userPerusahaanRepository.save(up);
        return toResponse(saved);
    }

    public UserPerusahaanResponse update(Long id, UpdateUserPerusahaanRequest request) {
        log.info("Update keanggotaan - id: {}", id);

        UserPerusahaan up = userPerusahaanRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Keanggotaan tidak ditemukan"));

        if (request.getPerusahaanId() != null) {
            up.setPerusahaan(resolvePerusahaan(request.getPerusahaanId()));
        }
        if (request.getCabangId() != null) {
            up.setCabang(resolveCabang(request.getCabangId()));
        }
        if (request.getRoleId() != null) {
            Role role = roleRepository.findById(request.getRoleId())
                    .orElseThrow(() -> new ResourceNotFoundException("Role tidak ditemukan"));
            up.setRole(role);
        }
        if (request.getStatus() != null && !request.getStatus().isBlank()) {
            String newStatus = request.getStatus();
            up.setStatus(newStatus);
            if ("0".equals(newStatus)) {
                up.setLeftAt(LocalDateTime.now());
            } else {
                up.setLeftAt(null);
            }
        }

        UserPerusahaan saved = userPerusahaanRepository.save(up);
        return toResponse(saved);
    }

    public void delete(Long id) {
        UserPerusahaan up = userPerusahaanRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Keanggotaan tidak ditemukan"));
        userPerusahaanRepository.delete(up);
        log.info("Keanggotaan id {} dihapus", id);
    }

    // ─── Helpers ─────────────────────────────────────────────────────────────

    private Perusahaan resolvePerusahaan(Long perusahaanId) {
        if (perusahaanId == null) {
            return null;
        }
        return perusahaanRepository.findById(perusahaanId)
                .orElseThrow(() -> new ResourceNotFoundException("Perusahaan tidak ditemukan"));
    }

    private Cabang resolveCabang(Long cabangId) {
        if (cabangId == null) {
            return null;
        }
        return cabangRepository.findById(cabangId)
                .orElseThrow(() -> new ResourceNotFoundException("Cabang tidak ditemukan"));
    }

    private UserPerusahaanResponse toResponse(UserPerusahaan up) {
        User user = up.getUser();
        Perusahaan perusahaan = up.getPerusahaan();
        Cabang cabang = up.getCabang();
        Role role = up.getRole();

        return UserPerusahaanResponse.builder()
                .id(up.getId())
                .userId(user != null ? user.getId() : null)
                .userNama(user != null ? user.getNama() : null)
                .userEmail(user != null ? user.getEmail() : null)
                .perusahaanId(perusahaan != null ? perusahaan.getId() : null)
                .perusahaanNama(perusahaan != null ? perusahaan.getNamaPerusahaan() : null)
                .cabangId(cabang != null ? cabang.getId() : null)
                .cabangNama(cabang != null ? cabang.getNamaCabang() : null)
                .roleId(role != null ? role.getId() : null)
                .roleNama(role != null ? role.getName() : null)
                .status(up.getStatus())
                .joinedAt(up.getJoinedAt())
                .leftAt(up.getLeftAt())
                .createdAt(up.getCreatedAt())
                .updatedAt(up.getUpdatedAt())
                .build();
    }
}
