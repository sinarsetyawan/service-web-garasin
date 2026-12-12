package com.bengkel.mitra_bengkel.repository;

import com.bengkel.mitra_bengkel.entity.EmailOtpCode;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Repository
public interface EmailOtpCodeRepository extends JpaRepository<EmailOtpCode, Long> {

    Optional<EmailOtpCode> findTopByUserIdAndUsedFalseOrderByCreatedAtDesc(Long userId);

    @Modifying
    @Transactional
    @Query("UPDATE EmailOtpCode c SET c.used = true WHERE c.user.id = :userId AND c.used = false")
    void invalidateAllByUserId(@Param("userId") Long userId);
}
