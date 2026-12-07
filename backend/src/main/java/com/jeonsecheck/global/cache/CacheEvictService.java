package com.jeonsecheck.global.cache;

import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class CacheEvictService {

    @CacheEvict(value = "regions", allEntries = true)
    public void evictRegions() {
        log.info("캐시 삭제: regions");
    }

    @CacheEvict(value = "riskyBuildings", allEntries = true)
    public void evictRiskyBuildings() {
        log.info("캐시 삭제: riskyBuildings");
    }

    @CacheEvict(value = "buildingDetail", allEntries = true)
    public void evictBuildingDetail() {
        log.info("캐시 삭제: buildingDetail");
    }

    @CacheEvict(value = "buildingMonthly", allEntries = true)
    public void evictBuildingMonthly() {
        log.info("캐시 삭제: buildingMonthly");
    }

    public void evictAll() {
        evictRegions();
        evictRiskyBuildings();
        evictBuildingDetail();
        evictBuildingMonthly();
    }
}
