package com.bengkel.mitra_bengkel.repository;

import com.bengkel.mitra_bengkel.entity.Role;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface RoleRepository extends JpaRepository<Role, Long> {
    Optional<Role> findByName(String name);

    Optional<Role> findByNameIgnoreCase(String name);

    @Query("SELECT r FROM Role r WHERE LOWER(r.name) LIKE LOWER(CONCAT('%', :search, '%')) " +
            "OR LOWER(r.description) LIKE LOWER(CONCAT('%', :search, '%'))")
    Page<Role> searchByKeyword(@Param("search") String search, Pageable pageable);

    @Query("SELECT r FROM Role r WHERE LOWER(r.name) NOT IN :excludedNames")
    Page<Role> findExcludingNames(@Param("excludedNames") List<String> excludedNames, Pageable pageable);

    @Query("SELECT r FROM Role r WHERE LOWER(r.name) NOT IN :excludedNames ORDER BY r.id ASC")
    List<Role> findAllExcludingNames(@Param("excludedNames") List<String> excludedNames);

    @Query("SELECT r FROM Role r WHERE " +
            "(LOWER(r.name) LIKE LOWER(CONCAT('%', :search, '%')) OR LOWER(r.description) LIKE LOWER(CONCAT('%', :search, '%'))) " +
            "AND LOWER(r.name) NOT IN :excludedNames")
    Page<Role> searchByKeywordExcludingNames(@Param("search") String search, @Param("excludedNames") List<String> excludedNames, Pageable pageable);
}
