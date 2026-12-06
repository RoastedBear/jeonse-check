package com.jeonsecheck.domain.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(
    name = "offi_trade",
    uniqueConstraints = @UniqueConstraint(
        name = "uk_trade",
        columnNames = {"building_id", "deal_date", "exclusive_area", "floor", "deal_amount"}
    ),
    indexes = @Index(name = "idx_trade_stat", columnList = "building_id, area_group, deal_date")
)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class OffiTrade {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "building_id", nullable = false)
    private Long buildingId;

    @Column(name = "deal_date", nullable = false)
    private LocalDate dealDate;

    @Column(name = "deal_amount", nullable = false)
    private Long dealAmount;

    @Column(name = "exclusive_area", nullable = false, precision = 6, scale = 2)
    private BigDecimal exclusiveArea;

    @Column(name = "area_group", nullable = false)
    private int areaGroup;

    /** null이면 0으로 저장 (UNIQUE에서 null끼리 중복 허용 문제) */
    @Column(name = "floor", nullable = false)
    private int floor;

    @Column(name = "offi_nm", length = 100)
    private String offiNm;

    @Column(name = "dealing_type", length = 10)
    private String dealingType;

    @Column(name = "cancelled", nullable = false)
    private boolean cancelled;

    @Column(name = "cancel_date")
    private LocalDate cancelDate;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    public static OffiTrade create(Long buildingId, LocalDate dealDate, Long dealAmount,
                                   BigDecimal exclusiveArea, Integer floor, String offiNm,
                                   String dealingType, boolean cancelled, LocalDate cancelDate) {
        OffiTrade t = new OffiTrade();
        t.buildingId = buildingId;
        t.dealDate = dealDate;
        t.dealAmount = dealAmount;
        t.exclusiveArea = exclusiveArea;
        t.areaGroup = AreaGroup.from(exclusiveArea);
        t.floor = floor != null ? floor : 0;
        t.offiNm = offiNm;
        t.dealingType = dealingType;
        t.cancelled = cancelled;
        t.cancelDate = cancelDate;
        t.createdAt = LocalDateTime.now();
        t.updatedAt = LocalDateTime.now();
        return t;
    }
}
