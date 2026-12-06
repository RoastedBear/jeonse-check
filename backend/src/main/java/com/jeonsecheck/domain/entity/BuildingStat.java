package com.jeonsecheck.domain.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(
    name = "building_stat",
    indexes = @Index(name = "idx_stat_ratio", columnList = "risk_level, jeonse_ratio")
)
@IdClass(BuildingStatId.class)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class BuildingStat {

    @Id
    @Column(name = "building_id", nullable = false)
    private Long buildingId;

    @Id
    @Column(name = "area_group", nullable = false)
    private int areaGroup;

    @Column(name = "sale_count", nullable = false)
    private int saleCount;

    @Column(name = "sale_avg")
    private Long saleAvg;

    @Column(name = "jeonse_count", nullable = false)
    private int jeonseCount;

    @Column(name = "jeonse_avg")
    private Long jeonseAvg;

    @Column(name = "jeonse_ratio", precision = 5, scale = 2)
    private BigDecimal jeonseRatio;

    @Enumerated(EnumType.STRING)
    @Column(name = "risk_level", length = 10, nullable = false)
    private RiskLevel riskLevel;

    @Column(name = "calculated_at", nullable = false)
    private LocalDate calculatedAt;

    public static BuildingStat create(Long buildingId, int areaGroup,
                                      int saleCount, Long saleAvg,
                                      int jeonseCount, Long jeonseAvg,
                                      BigDecimal jeonseRatio, LocalDate calculatedAt) {
        BuildingStat s = new BuildingStat();
        s.buildingId = buildingId;
        s.areaGroup = areaGroup;
        s.saleCount = saleCount;
        s.saleAvg = saleAvg;
        s.jeonseCount = jeonseCount;
        s.jeonseAvg = jeonseAvg;
        s.jeonseRatio = jeonseRatio;
        s.riskLevel = RiskLevel.of(jeonseRatio);
        s.calculatedAt = calculatedAt;
        return s;
    }
}
