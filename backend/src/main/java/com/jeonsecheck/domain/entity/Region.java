package com.jeonsecheck.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "region")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Region {

    @Id
    @Column(name = "lawd_cd", length = 5)
    private String lawdCd;

    @Column(name = "sido", length = 20, nullable = false)
    private String sido;

    @Column(name = "sgg_name", length = 20, nullable = false)
    private String sggName;

    public static Region of(String lawdCd, String sido, String sggName) {
        Region region = new Region();
        region.lawdCd = lawdCd;
        region.sido = sido;
        region.sggName = sggName;
        return region;
    }
}
