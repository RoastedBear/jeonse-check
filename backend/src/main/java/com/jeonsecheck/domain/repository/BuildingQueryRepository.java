package com.jeonsecheck.domain.repository;

import com.jeonsecheck.api.dto.RentItemResponse;
import com.jeonsecheck.api.dto.TradeItemResponse;
import com.jeonsecheck.domain.entity.*;
import com.querydsl.core.BooleanBuilder;
import com.querydsl.core.types.Projections;
import com.querydsl.jpa.impl.JPAQueryFactory;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
@RequiredArgsConstructor
public class BuildingQueryRepository {

    private final JPAQueryFactory queryFactory;

    private static final QBuilding B = QBuilding.building;
    private static final QOffiTrade T = QOffiTrade.offiTrade;
    private static final QOffiRent R = QOffiRent.offiRent;

    /** A-02: 건물 검색 (keyword ≥ 2자, 최대 20건) */
    public List<Building> searchBuildings(String keyword, String lawdCd) {
        BooleanBuilder where = new BooleanBuilder()
                .and(B.name.containsIgnoreCase(keyword)
                        .or(B.umdName.contains(keyword))
                        .or(B.jibun.contains(keyword)));
        if (lawdCd != null) where.and(B.lawdCd.eq(lawdCd));

        return queryFactory.selectFrom(B)
                .where(where)
                .limit(20)
                .fetch();
    }

    /** A-07: 매매 내역 (동적 필터, 최신순) */
    public Page<TradeItemResponse> findTrades(Long buildingId, Integer areaGroup, boolean includeCancelled, Pageable pageable) {
        BooleanBuilder where = new BooleanBuilder().and(T.buildingId.eq(buildingId));
        if (areaGroup != null) where.and(T.areaGroup.eq(areaGroup));
        if (!includeCancelled) where.and(T.cancelled.eq(false));

        List<TradeItemResponse> content = queryFactory
                .select(Projections.constructor(TradeItemResponse.class,
                        T.id, T.dealDate, T.dealAmount, T.exclusiveArea,
                        T.areaGroup, T.floor, T.dealingType, T.cancelled, T.cancelDate))
                .from(T)
                .where(where)
                .orderBy(T.dealDate.desc())
                .offset(pageable.getOffset())
                .limit(pageable.getPageSize())
                .fetch();

        Long total = queryFactory.select(T.count()).from(T).where(where).fetchOne();
        return new PageImpl<>(content, pageable, total != null ? total : 0);
    }

    /** A-08: 전월세 내역 (동적 필터, 최신순) */
    public Page<RentItemResponse> findRents(Long buildingId, Integer areaGroup, String type, Pageable pageable) {
        BooleanBuilder where = new BooleanBuilder().and(R.buildingId.eq(buildingId));
        if (areaGroup != null) where.and(R.areaGroup.eq(areaGroup));
        if ("JEONSE".equalsIgnoreCase(type)) where.and(R.monthlyRent.eq(0L));
        else if ("MONTHLY".equalsIgnoreCase(type)) where.and(R.monthlyRent.gt(0L));

        List<RentItemResponse> content = queryFactory
                .select(Projections.constructor(RentItemResponse.class,
                        R.id, R.dealDate, R.deposit, R.monthlyRent,
                        R.exclusiveArea, R.areaGroup, R.floor,
                        R.contractType, R.useRrRight))
                .from(R)
                .where(where)
                .orderBy(R.dealDate.desc())
                .offset(pageable.getOffset())
                .limit(pageable.getPageSize())
                .fetch();

        Long total = queryFactory.select(R.count()).from(R).where(where).fetchOne();
        return new PageImpl<>(content, pageable, total != null ? total : 0);
    }
}
