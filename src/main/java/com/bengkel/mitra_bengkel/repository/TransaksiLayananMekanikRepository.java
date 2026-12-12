package com.bengkel.mitra_bengkel.repository;

import com.bengkel.mitra_bengkel.entity.TransaksiLayananMekanik;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TransaksiLayananMekanikRepository extends JpaRepository<TransaksiLayananMekanik, Long> {

    List<TransaksiLayananMekanik> findByTransaksiLayananId(Long transaksiLayananId);

    @Query("SELECT tlm FROM TransaksiLayananMekanik tlm " +
            "JOIN FETCH tlm.mekanik m LEFT JOIN FETCH m.user " +
            "WHERE tlm.transaksiLayanan.id IN :ids")
    List<TransaksiLayananMekanik> findByTransaksiLayananIdIn(@Param("ids") List<Long> ids);

    boolean existsByMekanikId(Long mekanikId);
}
