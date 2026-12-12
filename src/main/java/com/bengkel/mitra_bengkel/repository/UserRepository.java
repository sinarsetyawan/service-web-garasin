package com.bengkel.mitra_bengkel.repository;

import com.bengkel.mitra_bengkel.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    Optional<User> findByGoogleId(String googleId);

    @Query("SELECT u FROM User u WHERE u.email = :email OR u.googleId = :googleId")
    Optional<User> findByEmailOrGoogleId(@Param("email") String email, @Param("googleId") String googleId);
}