package com.jeonsecheck.batch;

import com.jeonsecheck.domain.entity.Building;
import com.jeonsecheck.domain.repository.BuildingRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/** building 조회/생성을 담당하는 헬퍼. 같은 배치 실행 내에서 조회 결과를 캐싱한다. */
@Component
@RequiredArgsConstructor
public class BuildingUpsertHelper {

    private final BuildingRepository buildingRepository;
    private final Map<String, Long> cache = new ConcurrentHashMap<>();

    @Transactional
    public Long findOrCreate(String lawdCd, String umdName, String jibun,
                             String name, Integer buildYear) {
        String key = lawdCd + "|" + umdName + "|" + jibun;
        Long cached = cache.get(key);
        if (cached != null) return cached;

        Optional<Building> existing = buildingRepository.findByLawdCdAndUmdNameAndJibun(lawdCd, umdName, jibun);
        Long id;
        if (existing.isPresent()) {
            id = existing.get().getId();
        } else {
            Building building = Building.create(lawdCd, umdName, jibun, name, buildYear);
            id = buildingRepository.save(building).getId();
        }
        cache.put(key, id);
        return id;
    }

    public void clearCache() {
        cache.clear();
    }
}
