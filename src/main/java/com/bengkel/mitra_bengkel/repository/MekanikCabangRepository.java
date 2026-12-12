package com.bengkel.mitra_bengkel.repository;

import com.bengkel.mitra_bengkel.entity.MekanikCabang;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface MekanikCabangRepository extends JpaRepository<MekanikCabang, Long> {

    List<MekanikCabang> findByMekanikId(Long mekanikId);
}
