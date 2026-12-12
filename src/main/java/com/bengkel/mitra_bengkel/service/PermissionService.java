package com.bengkel.mitra_bengkel.service;

import com.bengkel.mitra_bengkel.dto.role.PermissionResponse;
import com.bengkel.mitra_bengkel.entity.Permission;
import com.bengkel.mitra_bengkel.repository.PermissionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PermissionService {

    private final PermissionRepository permissionRepository;

    public List<PermissionResponse> findAll() {
        return permissionRepository.findAll(Sort.by("code").ascending()).stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    private PermissionResponse mapToResponse(Permission p) {
        return PermissionResponse.builder()
                .id(p.getId())
                .code(p.getCode())
                .description(p.getDescription())
                .build();
    }
}
