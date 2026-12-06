package com.jeonsecheck.client.dto;

import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlRootElement;
import lombok.Getter;
import lombok.Setter;

@JacksonXmlRootElement(localName = "OpenAPI_ServiceResponse")
@Getter
@Setter
public class ApiErrorResponse {

    private CmmMsgHeader cmmMsgHeader;

    @Getter
    @Setter
    public static class CmmMsgHeader {
        private String errMsg;
        private String returnAuthMsg;
        private String resultCode;
        private String resultMsg;
    }
}
