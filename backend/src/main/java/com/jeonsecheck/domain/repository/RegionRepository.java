package com.jeonsecheck.domain.repository;

import com.jeonsecheck.domain.entity.Region;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RegionRepository extends JpaRepository<Region, String> {
}
