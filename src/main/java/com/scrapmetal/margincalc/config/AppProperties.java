package com.scrapmetal.margincalc.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app")
public record AppProperties(
        AdminProperties admin,
        ApisProperties apis
) {
    public record AdminProperties(
            String username,
            String password
    ) {
    }

    public record ApisProperties(
            MetalpriceProperties metalprice,
            OpenRouteServiceProperties openrouteservice
    ) {
    }

    public record MetalpriceProperties(
            String baseUrl,
            String apiKey,
            String syncCron,
            boolean fallbackEnabled
    ) {
    }

    public record OpenRouteServiceProperties(
            String baseUrl,
            String apiKey
    ) {
    }
}
