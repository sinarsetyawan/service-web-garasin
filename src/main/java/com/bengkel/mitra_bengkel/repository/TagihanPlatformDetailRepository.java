package com.bengkel.mitra_bengkel.repository;

import com.bengkel.mitra_bengkel.entity.TagihanPlatformDetail;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TagihanPlatformDetailRepository extends JpaRepository<TagihanPlatformDetail, Long> {

    List<TagihanPlatformDetail> findByTagihanPlatformId(Long tagihanPlatformId);
}
