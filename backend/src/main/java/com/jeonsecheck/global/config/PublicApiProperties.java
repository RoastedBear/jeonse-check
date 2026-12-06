package com.jeonsecheck.global.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "public-data")
@Getter
@Setter
public class PublicApiProperties {
    private String key;
}
