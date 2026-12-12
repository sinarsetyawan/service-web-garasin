package com.bengkel.mitra_bengkel.repository;

import com.bengkel.mitra_bengkel.entity.TotpResetToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Repository
public interface TotpResetTokenRepository extends JpaRepository<TotpResetToken, Long> {

    Optional<TotpResetToken> findByToken(String token);

    @Modifying
    @Transactional
    @Query("UPDATE TotpResetToken t SET t.used = true WHERE t.user.id = :userId AND t.used = false")
    void invalidateAllByUserId(@Param("userId") Long userId);
}
