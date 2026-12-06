package com.jeonsecheck.client;

import com.fasterxml.jackson.dataformat.xml.XmlMapper;
import com.jeonsecheck.client.dto.ApiErrorResponse;
import com.jeonsecheck.client.dto.OffiRentResponse;
import com.jeonsecheck.client.dto.OffiTradeResponse;
import com.jeonsecheck.global.config.PublicApiProperties;
import com.jeonsecheck.global.exception.PublicApiAuthException;
import com.jeonsecheck.global.exception.PublicApiLimitException;
import com.jeonsecheck.global.exception.PublicApiTemporaryException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

@Slf4j
@Component
public class PublicApiClient {

    private static final String TRADE_URL =
            "https://apis.data.go.kr/1613000/RTMSDataSvcOffiTrade/getRTMSDataSvcOffiTrade";
    private static final String RENT_URL =
            "https://apis.data.go.kr/1613000/RTMSDataSvcOffiRent/getRTMSDataSvcOffiRent";
    private static final int NUM_OF_ROWS = 1000;
    private static final int[] RETRY_DELAYS_MS = {1000, 2000, 4000};

    private final RestClient restClient;
    private final XmlMapper xmlMapper;
    private final String serviceKey;

    public PublicApiClient(PublicApiProperties props, XmlMapper xmlMapper) {
        this.serviceKey = props.getKey();
        this.xmlMapper = xmlMapper;
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(httpClient);
        factory.setReadTimeout(Duration.ofSeconds(10));
        this.restClient = RestClient.builder().requestFactory(factory).build();
    }

    /** 매매 실거래 전체 목록 반환 (여러 페이지 자동 수집) */
    public List<OffiTradeResponse.TradeItem> getAllTrades(String lawdCd, String dealYm) {
        List<OffiTradeResponse.TradeItem> all = new ArrayList<>();
        int pageNo = 1;
        do {
            int finalPageNo = pageNo;
            OffiTradeResponse response = fetchWithRetry(() ->
                    fetchTradePage(lawdCd, dealYm, finalPageNo));
            all.addAll(response.getBody().getItemList());
            if (all.size() >= response.getBody().getTotalCount()) break;
            pageNo++;
        } while (true);
        log.info("매매 수집 완료 lawdCd={} dealYm={} 건수={}", lawdCd, dealYm, all.size());
        return all;
    }

    /** 전월세 실거래 전체 목록 반환 (여러 페이지 자동 수집) */
    public List<OffiRentResponse.RentItem> getAllRents(String lawdCd, String dealYm) {
        List<OffiRentResponse.RentItem> all = new ArrayList<>();
        int pageNo = 1;
        do {
            int finalPageNo = pageNo;
            OffiRentResponse response = fetchWithRetry(() ->
                    fetchRentPage(lawdCd, dealYm, finalPageNo));
            all.addAll(response.getBody().getItemList());
            if (all.size() >= response.getBody().getTotalCount()) break;
            pageNo++;
        } while (true);
        log.info("전월세 수집 완료 lawdCd={} dealYm={} 건수={}", lawdCd, dealYm, all.size());
        return all;
    }

    private OffiTradeResponse fetchTradePage(String lawdCd, String dealYm, int pageNo) {
        URI uri = buildUri(TRADE_URL, lawdCd, dealYm, pageNo);
        String xml = execute(uri);
        return parse(xml, OffiTradeResponse.class);
    }

    private OffiRentResponse fetchRentPage(String lawdCd, String dealYm, int pageNo) {
        URI uri = buildUri(RENT_URL, lawdCd, dealYm, pageNo);
        String xml = execute(uri);
        return parse(xml, OffiRentResponse.class);
    }

    private URI buildUri(String baseUrl, String lawdCd, String dealYm, int pageNo) {
        return UriComponentsBuilder.fromHttpUrl(baseUrl)
                .queryParam("serviceKey", serviceKey)
                .queryParam("LAWD_CD", lawdCd)
                .queryParam("DEAL_YMD", dealYm)
                .queryParam("pageNo", pageNo)
                .queryParam("numOfRows", NUM_OF_ROWS)
                .build()
                .encode()
                .toUri();
    }

    private String execute(URI uri) {
        String maskedUri = uri.toString().replaceAll("serviceKey=[^&]+", "serviceKey=***");
        log.debug("API 호출: {}", maskedUri);
        try {
            return restClient.get()
                    .uri(uri)
                    .retrieve()
                    .body(String.class);
        } catch (ResourceAccessException e) {
            throw new PublicApiTemporaryException("API 연결 오류: " + e.getMessage(), e);
        } catch (Exception e) {
            if (e.getMessage() != null && e.getMessage().contains("5")) {
                throw new PublicApiTemporaryException("서버 오류: " + e.getMessage(), e);
            }
            throw new PublicApiTemporaryException("API 호출 오류: " + e.getMessage(), e);
        }
    }

    private <T> T parse(String xml, Class<T> type) {
        try {
            if (xml.contains("<OpenAPI_ServiceResponse>")) {
                ApiErrorResponse error = xmlMapper.readValue(xml, ApiErrorResponse.class);
                String errMsg = error.getCmmMsgHeader() != null
                        ? error.getCmmMsgHeader().getErrMsg() : "알 수 없는 오류";
                if (errMsg != null && errMsg.contains("LIMITED_NUMBER_OF_SERVICE_REQUESTS")) {
                    throw new PublicApiLimitException("일일 트래픽 초과: " + errMsg);
                }
                throw new PublicApiAuthException("인증 오류: " + errMsg);
            }
            return xmlMapper.readValue(xml, type);
        } catch (PublicApiAuthException | PublicApiLimitException e) {
            throw e;
        } catch (Exception e) {
            throw new PublicApiTemporaryException("XML 파싱 오류: " + e.getMessage(), e);
        }
    }

    private <T> T fetchWithRetry(java.util.function.Supplier<T> action) {
        PublicApiTemporaryException lastException = null;
        for (int i = 0; i <= RETRY_DELAYS_MS.length; i++) {
            try {
                return action.get();
            } catch (PublicApiTemporaryException e) {
                lastException = e;
                if (i < RETRY_DELAYS_MS.length) {
                    log.warn("일시 오류 재시도 {}/3: {}", i + 1, e.getMessage());
                    try {
                        Thread.sleep(RETRY_DELAYS_MS[i]);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        throw e;
                    }
                }
            }
        }
        throw lastException;
    }
}
