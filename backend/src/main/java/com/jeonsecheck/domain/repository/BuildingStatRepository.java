package com.jeonsecheck.domain.repository;

import com.jeonsecheck.domain.entity.BuildingStat;
import com.jeonsecheck.domain.entity.BuildingStatId;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BuildingStatRepository extends JpaRepository<BuildingStat, BuildingStatId> {
}
