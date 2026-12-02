package com.scrapmetal.margincalc.config;

import com.scrapmetal.margincalc.service.external.metalprice.MetalPriceUnit;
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
            boolean fallbackEnabled,
            MetalPriceUnit unit,
            long minManualRefreshIntervalSeconds
    ) {
        public MetalpriceProperties {
            if (unit == null) {
                unit = MetalPriceUnit.OUNCE;
            }
            if (minManualRefreshIntervalSeconds <= 0) {
                minManualRefreshIntervalSeconds = 300;
            }
        }
    }

    public record OpenRouteServiceProperties(
            String baseUrl,
            String apiKey
    ) {
    }
}
