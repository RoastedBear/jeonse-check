package com.jeonsecheck.api.controller;

import com.jeonsecheck.api.dto.*;
import com.jeonsecheck.api.service.BuildingService;
import com.jeonsecheck.global.exception.BusinessException;
import com.jeonsecheck.global.exception.ErrorCode;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(BuildingController.class)
@Import(com.jeonsecheck.global.exception.GlobalExceptionHandler.class)
@ActiveProfiles("test")
class BuildingControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private BuildingService buildingService;

    // ── A-05 건물 상세 ───────────────────────────────────────────────────────

    @Test
    void 건물_상세_200() throws Exception {
        BuildingDetailResponse resp = new BuildingDetailResponse(
                1L, "테스트빌딩", "서울 마포구 상암동 0100",
                2020,
                List.of(new BuildingDetailResponse.StatDto(30, "20~30㎡", 4, 15000L, 11, 13000L,
                        new BigDecimal("86.67"), "DANGER")),
                LocalDate.now());

        when(buildingService.getBuildingDetail(1L)).thenReturn(resp);

        mockMvc.perform(get("/api/buildings/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("테스트빌딩"))
                .andExpect(jsonPath("$.stats[0].riskLevel").value("DANGER"));
    }

    @Test
    void 건물_상세_404() throws Exception {
        when(buildingService.getBuildingDetail(999L))
                .thenThrow(new BusinessException(ErrorCode.BUILDING_NOT_FOUND));

        mockMvc.perform(get("/api/buildings/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("BUILDING_NOT_FOUND"));
    }

    // ── A-03 위험 건물 목록 ──────────────────────────────────────────────────

    @Test
    void 위험_건물_목록_200() throws Exception {
        RiskyBuildingResponse item = new RiskyBuildingResponse(
                1L, "테스트빌딩", "서울 마포구 상암동 0100",
                30, "20~30㎡", new BigDecimal("86.67"), "DANGER");
        PageResponse<RiskyBuildingResponse> page = new PageResponse<>(List.of(item), 0, 20, 1L);

        when(buildingService.getRiskyBuildings(isNull(), any(), eq(0), eq(20))).thenReturn(page);

        mockMvc.perform(get("/api/buildings/risky"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].riskLevel").value("DANGER"))
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    // ── A-02 건물 검색 ───────────────────────────────────────────────────────

    @Test
    void 건물_검색_200() throws Exception {
        when(buildingService.search(eq("상암"), isNull()))
                .thenReturn(List.of(new BuildingSearchResponse(1L, "이안상암", "서울 마포구 상암동 1654")));

        mockMvc.perform(get("/api/buildings/search").param("keyword", "상암"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("이안상암"));
    }

    @Test
    void 건물_검색_400_키워드_1자() throws Exception {
        when(buildingService.search(eq("상"), isNull()))
                .thenThrow(new BusinessException(ErrorCode.INVALID_PARAMETER, "검색어는 2자 이상이어야 합니다."));

        mockMvc.perform(get("/api/buildings/search").param("keyword", "상"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_PARAMETER"));
    }
}
