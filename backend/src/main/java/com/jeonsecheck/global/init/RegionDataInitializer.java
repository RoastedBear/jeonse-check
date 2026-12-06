package com.jeonsecheck.global.init;

import com.jeonsecheck.domain.entity.Region;
import com.jeonsecheck.domain.repository.RegionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class RegionDataInitializer implements ApplicationRunner {

    private final RegionRepository regionRepository;

    private static final List<String[]> SEOUL_REGIONS = List.of(
        new String[]{"11110", "종로구"},
        new String[]{"11140", "중구"},
        new String[]{"11170", "용산구"},
        new String[]{"11200", "성동구"},
        new String[]{"11215", "광진구"},
        new String[]{"11230", "동대문구"},
        new String[]{"11260", "중랑구"},
        new String[]{"11290", "성북구"},
        new String[]{"11305", "강북구"},
        new String[]{"11320", "도봉구"},
        new String[]{"11350", "노원구"},
        new String[]{"11380", "은평구"},
        new String[]{"11410", "서대문구"},
        new String[]{"11440", "마포구"},
        new String[]{"11470", "양천구"},
        new String[]{"11500", "강서구"},
        new String[]{"11530", "구로구"},
        new String[]{"11545", "금천구"},
        new String[]{"11560", "영등포구"},
        new String[]{"11590", "동작구"},
        new String[]{"11620", "관악구"},
        new String[]{"11650", "서초구"},
        new String[]{"11680", "강남구"},
        new String[]{"11710", "송파구"},
        new String[]{"11740", "강동구"}
    );

    @Override
    public void run(ApplicationArguments args) {
        long count = regionRepository.count();
        if (count == 25) return;

        List<Region> regions = SEOUL_REGIONS.stream()
                .map(r -> Region.of(r[0], "서울특별시", r[1]))
                .toList();
        regionRepository.saveAll(regions);
        log.info("서울 25개 구 초기 데이터 적재 완료");
    }
}
