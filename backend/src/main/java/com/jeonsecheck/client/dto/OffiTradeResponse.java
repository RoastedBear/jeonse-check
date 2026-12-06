package com.jeonsecheck.client.dto;

import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlElementWrapper;
import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlProperty;
import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlRootElement;
import lombok.Getter;
import lombok.Setter;

import java.util.Collections;
import java.util.List;

@JacksonXmlRootElement(localName = "response")
@Getter
@Setter
public class OffiTradeResponse {

    private Header header;
    private Body body;

    @Getter
    @Setter
    public static class Header {
        private String resultCode;
        private String resultMsg;
    }

    @Getter
    @Setter
    public static class Body {
        private Items items;
        private int numOfRows;
        private int pageNo;
        private int totalCount;

        public List<TradeItem> getItemList() {
            if (items == null || items.getItem() == null) return Collections.emptyList();
            return items.getItem();
        }
    }

    @Getter
    @Setter
    public static class Items {
        @JacksonXmlElementWrapper(useWrapping = false)
        @JacksonXmlProperty(localName = "item")
        private List<TradeItem> item;
    }

    @Getter
    @Setter
    public static class TradeItem {
        private String sggCd;
        private String umdNm;
        private String jibun;
        private String offiNm;
        private String buildYear;
        private String excluUseAr;
        private String floor;
        private String dealYear;
        private String dealMonth;
        private String dealDay;
        private String dealAmount;
        private String cdealType;
        private String cdealDay;
        private String dealingGbn;
    }
}
