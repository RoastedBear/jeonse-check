package com.jeonsecheck.domain.repository;

import com.jeonsecheck.domain.entity.Building;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface BuildingRepository extends JpaRepository<Building, Long> {
    Optional<Building> findByLawdCdAndUmdNameAndJibun(String lawdCd, String umdName, String jibun);
}
