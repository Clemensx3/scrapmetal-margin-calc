package com.scrapmetal.margincalc.service.external.routing;

import com.scrapmetal.margincalc.config.AppProperties;
import com.scrapmetal.margincalc.domain.CountryCode;
import com.scrapmetal.margincalc.service.external.ExternalApiException;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Component
public class OpenRouteServiceClient {

    private static final BigDecimal METERS_PER_KM = new BigDecimal("1000");

    private final AppProperties appProperties;
    private final RestClient restClient;

    public OpenRouteServiceClient(AppProperties appProperties, RestClient.Builder restClientBuilder) {
        this.appProperties = appProperties;
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(5));
        requestFactory.setReadTimeout(Duration.ofSeconds(8));
        this.restClient = restClientBuilder
                .requestFactory(requestFactory)
                .baseUrl(appProperties.apis().openrouteservice().baseUrl())
                .build();
    }

    public Optional<Coordinates> geocode(CountryCode countryCode, String locationQuery) {
        String apiKey = requireApiKey();
        if (locationQuery == null || locationQuery.isBlank()) {
            return Optional.empty();
        }

        Optional<String> countryFilter = (countryCode != null && countryCode != CountryCode.OTHER)
                ? Optional.of(countryCode.name())
                : Optional.empty();

        GeocodeResponse response;
        try {
            response = restClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/geocode/search")
                            .queryParam("api_key", apiKey)
                            .queryParam("text", locationQuery.trim())
                            .queryParam("size", 1)
                            .queryParamIfPresent("boundary.country", countryFilter)
                            .build())
                    .retrieve()
                    .body(GeocodeResponse.class);
        } catch (RestClientException ex) {
            throw new ExternalApiException("OpenRouteService geocoding failed: " + ex.getMessage(), ex);
        }

        if (response == null || response.features() == null || response.features().isEmpty()) {
            return Optional.empty();
        }

        GeocodeGeometry geometry = response.features().getFirst().geometry();
        if (geometry == null || geometry.coordinates() == null || geometry.coordinates().size() < 2) {
            return Optional.empty();
        }

        // GeoJSON coordinates order is [longitude, latitude]
        BigDecimal lon = geometry.coordinates().get(0);
        BigDecimal lat = geometry.coordinates().get(1);
        return Optional.of(new Coordinates(lat, lon));
    }

    public RouteSummary calculateHgvRoute(Coordinates origin, Coordinates destination) {
        String apiKey = requireApiKey();
        Map<String, Object> body = Map.of(
                "coordinates", List.of(
                        List.of(origin.longitude(), origin.latitude()),
                        List.of(destination.longitude(), destination.latitude())
                )
        );

        DirectionsResponse response;
        try {
            response = restClient.post()
                    .uri("/v2/directions/driving-hgv/json")
                    .header("Authorization", apiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(DirectionsResponse.class);
        } catch (RestClientException ex) {
            throw new ExternalApiException("OpenRouteService HGV routing failed: " + ex.getMessage(), ex);
        }

        if (response == null || response.routes() == null || response.routes().isEmpty()
                || response.routes().getFirst().summary() == null) {
            throw new ExternalApiException("OpenRouteService returned no HGV route summary.");
        }

        DirectionsSummary summary = response.routes().getFirst().summary();
        if (summary.distance() == null) {
            throw new ExternalApiException("OpenRouteService route summary missing distance.");
        }

        BigDecimal distanceKm = summary.distance().divide(METERS_PER_KM, 2, RoundingMode.HALF_UP);
        int durationMinutes = summary.duration() != null
                ? (int) Math.round(summary.duration().doubleValue() / 60.0)
                : 0;

        return new RouteSummary(distanceKm, durationMinutes);
    }

    private String requireApiKey() {
        String apiKey = appProperties.apis().openrouteservice().apiKey();
        if (apiKey == null || apiKey.isBlank()) {
            throw new ExternalApiException("OpenRouteService API key is not configured.");
        }
        return apiKey.trim();
    }

    record GeocodeResponse(List<GeocodeFeature> features) {
    }

    record GeocodeFeature(GeocodeGeometry geometry) {
    }

    record GeocodeGeometry(List<BigDecimal> coordinates) {
    }

    record DirectionsResponse(List<DirectionsRoute> routes) {
    }

    record DirectionsRoute(DirectionsSummary summary) {
    }

    record DirectionsSummary(BigDecimal distance, BigDecimal duration) {
    }
}
