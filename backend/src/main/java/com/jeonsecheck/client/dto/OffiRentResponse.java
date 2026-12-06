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
public class OffiRentResponse {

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

        public List<RentItem> getItemList() {
            if (items == null || items.getItem() == null) return Collections.emptyList();
            return items.getItem();
        }
    }

    @Getter
    @Setter
    public static class Items {
        @JacksonXmlElementWrapper(useWrapping = false)
        @JacksonXmlProperty(localName = "item")
        private List<RentItem> item;
    }

    @Getter
    @Setter
    public static class RentItem {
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
        private String deposit;
        private String monthlyRent;
        private String contractType;
        private String contractTerm;
        private String preDeposit;
        private String preMonthlyRent;
        private String useRRRight;
    }
}
