package com.jeonsecheck.client;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.dataformat.xml.XmlMapper;
import com.jeonsecheck.client.dto.OffiRentResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class OffiRentResponseParsingTest {

    private XmlMapper xmlMapper;

    @BeforeEach
    void setUp() {
        xmlMapper = XmlMapper.builder()
                .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false)
                .build();
    }

    @Test
    void 전월세_샘플_아이템_목록_파싱() throws Exception {
        OffiRentResponse response = parse("/sample/offi-rent.xml");
        List<OffiRentResponse.RentItem> items = response.getBody().getItemList();

        assertThat(response.getHeader().getResultCode()).isEqualTo("000");
        assertThat(response.getBody().getTotalCount()).isEqualTo(397);
        assertThat(items).hasSize(3);
    }

    @Test
    void 전세_항목_파싱() throws Exception {
        // 첫 번째: 전세(monthlyRent=0), contractType 공백
        OffiRentResponse.RentItem jeonse = parse("/sample/offi-rent.xml")
                .getBody().getItemList().get(0);

        assertThat(jeonse.getMonthlyRent()).isEqualTo("0");
        assertThat(jeonse.getContractType()).isEqualTo(" "); // 공백
        assertThat(jeonse.getDeposit()).isEqualTo("12,800");
        assertThat(jeonse.getJibun()).isEqualTo("36");
    }

    @Test
    void 갱신_월세_항목_파싱() throws Exception {
        // 두 번째: 갱신 월세
        OffiRentResponse.RentItem renewal = parse("/sample/offi-rent.xml")
                .getBody().getItemList().get(1);

        assertThat(renewal.getContractType()).isEqualTo("갱신");
        assertThat(renewal.getMonthlyRent()).isEqualTo("77");
        assertThat(renewal.getPreDeposit()).isEqualTo("1,000");
        assertThat(renewal.getPreMonthlyRent()).isEqualTo("73");
    }

    @Test
    void A동_건물명_파싱() throws Exception {
        // 세 번째: offiNm="A동", buildYear 공백
        OffiRentResponse.RentItem third = parse("/sample/offi-rent.xml")
                .getBody().getItemList().get(2);

        assertThat(third.getOffiNm()).isEqualTo("A동");
        assertThat(third.getBuildYear()).isEqualTo(" "); // 공백
    }

    @Test
    void 계약갱신요구권_공백_파싱() throws Exception {
        OffiRentResponse.RentItem first = parse("/sample/offi-rent.xml")
                .getBody().getItemList().get(0);

        assertThat(first.getUseRRRight()).isEqualTo(" ");
    }

    private OffiRentResponse parse(String path) throws Exception {
        try (InputStream is = getClass().getResourceAsStream(path)) {
            assertThat(is).as("샘플 파일을 찾을 수 없음: " + path).isNotNull();
            return xmlMapper.readValue(is, OffiRentResponse.class);
        }
    }
}
