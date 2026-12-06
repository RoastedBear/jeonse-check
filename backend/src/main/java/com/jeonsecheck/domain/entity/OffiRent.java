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
    name = "offi_rent",
    uniqueConstraints = @UniqueConstraint(
        name = "uk_rent",
        columnNames = {"building_id", "deal_date", "exclusive_area", "floor", "deposit", "monthly_rent"}
    ),
    indexes = @Index(name = "idx_rent_stat", columnList = "building_id, area_group, deal_date")
)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class OffiRent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "building_id", nullable = false)
    private Long buildingId;

    @Column(name = "deal_date", nullable = false)
    private LocalDate dealDate;

    @Column(name = "deposit", nullable = false)
    private Long deposit;

    @Column(name = "monthly_rent", nullable = false)
    private Long monthlyRent;

    @Column(name = "exclusive_area", nullable = false, precision = 6, scale = 2)
    private BigDecimal exclusiveArea;

    @Column(name = "area_group", nullable = false)
    private int areaGroup;

    /** null이면 0으로 저장 */
    @Column(name = "floor", nullable = false)
    private int floor;

    @Column(name = "offi_nm", length = 100)
    private String offiNm;

    @Column(name = "contract_type", length = 10)
    private String contractType;

    @Column(name = "contract_term", length = 20)
    private String contractTerm;

    @Column(name = "pre_deposit")
    private Long preDeposit;

    @Column(name = "pre_monthly_rent")
    private Long preMonthlyRent;

    @Column(name = "use_rr_right", nullable = false)
    private boolean useRrRight;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    public static OffiRent create(Long buildingId, LocalDate dealDate, Long deposit,
                                  Long monthlyRent, BigDecimal exclusiveArea, Integer floor,
                                  String offiNm, String contractType, String contractTerm,
                                  Long preDeposit, Long preMonthlyRent, boolean useRrRight) {
        OffiRent r = new OffiRent();
        r.buildingId = buildingId;
        r.dealDate = dealDate;
        r.deposit = deposit;
        r.monthlyRent = monthlyRent;
        r.exclusiveArea = exclusiveArea;
        r.areaGroup = AreaGroup.from(exclusiveArea);
        r.floor = floor != null ? floor : 0;
        r.offiNm = offiNm;
        r.contractType = contractType;
        r.contractTerm = contractTerm;
        r.preDeposit = preDeposit;
        r.preMonthlyRent = preMonthlyRent;
        r.useRrRight = useRrRight;
        r.createdAt = LocalDateTime.now();
        r.updatedAt = LocalDateTime.now();
        return r;
    }
}
