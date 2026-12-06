package com.jeonsecheck.client;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.dataformat.xml.XmlMapper;
import com.jeonsecheck.client.dto.OffiTradeResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class OffiTradeResponseParsingTest {

    private XmlMapper xmlMapper;

    @BeforeEach
    void setUp() {
        xmlMapper = XmlMapper.builder()
                .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false)
                .build();
    }

    @Test
    void 매매_샘플_헤더_파싱() throws Exception {
        OffiTradeResponse response = parse("/sample/offi-trade.xml");

        assertThat(response.getHeader().getResultCode()).isEqualTo("000");
        assertThat(response.getHeader().getResultMsg()).isEqualTo("OK");
    }

    @Test
    void 매매_샘플_바디_메타데이터_파싱() throws Exception {
        OffiTradeResponse response = parse("/sample/offi-trade.xml");

        assertThat(response.getBody().getTotalCount()).isEqualTo(77);
        assertThat(response.getBody().getPageNo()).isEqualTo(1);
        assertThat(response.getBody().getNumOfRows()).isEqualTo(3);
    }

    @Test
    void 매매_샘플_아이템_목록_파싱() throws Exception {
        OffiTradeResponse response = parse("/sample/offi-trade.xml");
        List<OffiTradeResponse.TradeItem> items = response.getBody().getItemList();

        assertThat(items).hasSize(3);
    }

    @Test
    void 매매_첫번째_아이템_필드_파싱() throws Exception {
        OffiTradeResponse response = parse("/sample/offi-trade.xml");
        OffiTradeResponse.TradeItem first = response.getBody().getItemList().get(0);

        assertThat(first.getSggCd()).isEqualTo("11440");
        assertThat(first.getUmdNm()).isEqualTo("상암동");
        assertThat(first.getJibun()).isEqualTo("1654");
        assertThat(first.getOffiNm()).isEqualTo("DMC 이안상암1단지");
        assertThat(first.getDealAmount()).isEqualTo("78,000");
        assertThat(first.getExcluUseAr()).isEqualTo("99.97");
        assertThat(first.getFloor()).isEqualTo("17");
        assertThat(first.getDealYear()).isEqualTo("2025");
        assertThat(first.getDealMonth()).isEqualTo("10");
        assertThat(first.getDealDay()).isEqualTo("29");
        assertThat(first.getBuildYear()).isEqualTo("2007");
    }

    @Test
    void 해제_거래_공백_필드_파싱() throws Exception {
        OffiTradeResponse response = parse("/sample/offi-trade.xml");
        OffiTradeResponse.TradeItem first = response.getBody().getItemList().get(0);

        // 해제 없는 거래: cdealType이 공백 한 칸으로 옴
        assertThat(first.getCdealType()).isEqualTo(" ");
        assertThat(first.getCdealDay()).isEqualTo(" ");
    }

    private OffiTradeResponse parse(String path) throws Exception {
        try (InputStream is = getClass().getResourceAsStream(path)) {
            assertThat(is).as("샘플 파일을 찾을 수 없음: " + path).isNotNull();
            return xmlMapper.readValue(is, OffiTradeResponse.class);
        }
    }
}
