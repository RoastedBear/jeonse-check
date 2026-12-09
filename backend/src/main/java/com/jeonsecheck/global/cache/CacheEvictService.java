package com.jeonsecheck.global.cache;

import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Caching;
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

    // 내부 호출은 프록시를 거치지 않으므로 @Caching으로 직접 선언
    @Caching(evict = {
        @CacheEvict(value = "regions", allEntries = true),
        @CacheEvict(value = "riskyBuildings", allEntries = true),
        @CacheEvict(value = "buildingDetail", allEntries = true),
        @CacheEvict(value = "buildingMonthly", allEntries = true)
    })
    public void evictAll() {
        log.info("캐시 전체 삭제: regions, riskyBuildings, buildingDetail, buildingMonthly");
    }
}
