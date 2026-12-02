package com.scrapmetal.margincalc.service.external.metalprice;

import com.scrapmetal.margincalc.config.AppProperties;
import com.scrapmetal.margincalc.service.external.ExternalApiException;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class MetalPriceApiClient {

    private final AppProperties appProperties;
    private final RestClient restClient;

    public MetalPriceApiClient(AppProperties appProperties, RestClient.Builder restClientBuilder) {
        this.appProperties = appProperties;
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(5));
        requestFactory.setReadTimeout(Duration.ofSeconds(8));
        this.restClient = restClientBuilder
                .requestFactory(requestFactory)
                .baseUrl(appProperties.apis().metalprice().baseUrl())
                .build();
    }

    public Map<String, BigDecimal> fetchLatestPricesPerTonEur(Collection<String> symbols) {
        String apiKey = appProperties.apis().metalprice().apiKey();
        if (apiKey == null || apiKey.isBlank()) {
            throw new ExternalApiException("MetalpriceAPI key is not configured.");
        }

        List<String> normalizedSymbols = symbols.stream()
                .filter(s -> s != null && !s.isBlank())
                .map(s -> s.trim().toUpperCase())
                .distinct()
                .sorted()
                .toList();

        if (normalizedSymbols.isEmpty()) {
            return Map.of();
        }

        String currenciesParam = String.join(",", normalizedSymbols);
        MetalpriceApiResponse response;
        try {
            response = restClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/latest")
                            .queryParam("api_key", apiKey.trim())
                            .queryParam("base", "EUR")
                            .queryParam("currencies", currenciesParam)
                            .build())
                    .retrieve()
                    .body(MetalpriceApiResponse.class);
        } catch (RestClientException ex) {
            throw new ExternalApiException("MetalpriceAPI request failed: " + ex.getMessage(), ex);
        }

        if (response == null || !response.success() || response.rates() == null || response.rates().isEmpty()) {
            throw new ExternalApiException("MetalpriceAPI returned an unsuccessful or empty response.");
        }

        MetalPriceUnit unit = appProperties.apis().metalprice().unit();
        Map<String, BigDecimal> pricesPerTon = new LinkedHashMap<>();

        for (String symbol : normalizedSymbols) {
            BigDecimal eurPerUnit = resolveEurPerUnit(response.rates(), symbol);
            if (eurPerUnit != null && eurPerUnit.compareTo(BigDecimal.ZERO) > 0) {
                BigDecimal eurPerTon = eurPerUnit
                        .multiply(unit.unitsPerMetricTon())
                        .setScale(2, RoundingMode.HALF_UP);
                pricesPerTon.put(symbol, eurPerTon);
            }
        }

        if (pricesPerTon.isEmpty()) {
            throw new ExternalApiException("MetalpriceAPI response did not contain usable rates for requested symbols.");
        }

        return pricesPerTon;
    }

    private BigDecimal resolveEurPerUnit(Map<String, BigDecimal> rates, String symbol) {
        BigDecimal directEurPerUnit = rates.get("EUR" + symbol);
        if (directEurPerUnit != null && directEurPerUnit.compareTo(BigDecimal.ZERO) > 0) {
            return directEurPerUnit;
        }
        BigDecimal unitsPerEur = rates.get(symbol);
        if (unitsPerEur != null && unitsPerEur.compareTo(BigDecimal.ZERO) > 0) {
            return BigDecimal.ONE.divide(unitsPerEur, 12, RoundingMode.HALF_UP);
        }
        return null;
    }

    record MetalpriceApiResponse(
            boolean success,
            String base,
            Long timestamp,
            Map<String, BigDecimal> rates
    ) {
    }
}
