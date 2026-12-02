package com.scrapmetal.margincalc.service.external.routing;

import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import com.scrapmetal.margincalc.TestcontainersConfiguration;
import com.scrapmetal.margincalc.domain.CountryCode;
import com.scrapmetal.margincalc.repository.RouteDistanceCacheRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.math.BigDecimal;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.assertj.core.api.Assertions.assertThat;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@ActiveProfiles("test")
class RouteDistanceServiceIntegrationTests {

    @RegisterExtension
    static WireMockExtension wireMock = WireMockExtension.newInstance()
            .options(wireMockConfig().dynamicPort())
            .build();

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("app.apis.openrouteservice.base-url", wireMock::baseUrl);
        registry.add("app.apis.openrouteservice.api-key", () -> "test-ors-key");
    }

    @Autowired
    private RouteDistanceService routeDistanceService;

    @Autowired
    private RouteDistanceCacheRepository routeDistanceCacheRepository;

    @BeforeEach
    void setUp() {
        wireMock.resetAll();
        routeDistanceCacheRepository.deleteAll();
    }

    @Test
    void geocodesPickupCalculatesHgvRouteAndCachesResultInDatabase() {
        wireMock.stubFor(get(urlPathEqualTo("/geocode/search"))
                .withQueryParam("api_key", equalTo("test-ors-key"))
                .withQueryParam("text", equalTo("39100 Bozen"))
                .withQueryParam("boundary.country", equalTo("IT"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {
                                  "features": [
                                    {
                                      "geometry": {
                                        "type": "Point",
                                        "coordinates": [11.354758, 46.498295]
                                      }
                                    }
                                  ]
                                }
                                """)));

        wireMock.stubFor(post(urlPathEqualTo("/v2/directions/driving-hgv/json"))
                .withHeader("Authorization", equalTo("test-ors-key"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {
                                  "routes": [
                                    {
                                      "summary": {
                                        "distance": 284650.0,
                                        "duration": 13500.0
                                      }
                                    }
                                  ]
                                }
                                """)));

        Coordinates munichCoords = new Coordinates(new BigDecimal("48.135125"), new BigDecimal("11.581981"));

        RouteDistanceResult first = routeDistanceService.resolveDistance(
                CountryCode.IT, "39100 Bozen",
                CountryCode.DE, "80331 München",
                munichCoords
        );

        assertThat(first.available()).isTrue();
        assertThat(first.fromCache()).isFalse();
        assertThat(first.distanceKm()).isEqualByComparingTo("284.65");
        assertThat(first.durationMinutes()).isEqualTo(225);

        RouteDistanceResult second = routeDistanceService.resolveDistance(
                CountryCode.IT, "  39100   bozen ",
                CountryCode.DE, "80331   MÜNCHEN",
                munichCoords
        );

        assertThat(second.available()).isTrue();
        assertThat(second.fromCache()).isTrue();
        assertThat(second.distanceKm()).isEqualByComparingTo("284.65");
        assertThat(second.durationMinutes()).isEqualTo(225);

        wireMock.verify(1, getRequestedFor(urlPathEqualTo("/geocode/search")));
        wireMock.verify(1, postRequestedFor(urlPathEqualTo("/v2/directions/driving-hgv/json")));
    }

    @Test
    void geocodesBothEndpointsWhenDestinationCoordinatesAreUnknown() {
        wireMock.stubFor(get(urlPathEqualTo("/geocode/search"))
                .withQueryParam("text", equalTo("6020 Innsbruck"))
                .withQueryParam("boundary.country", equalTo("AT"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {"features": [{"geometry": {"coordinates": [11.404102, 47.269212]}}]}
                                """)));

        wireMock.stubFor(get(urlPathEqualTo("/geocode/search"))
                .withQueryParam("text", equalTo("25121 Brescia"))
                .withQueryParam("boundary.country", equalTo("IT"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {"features": [{"geometry": {"coordinates": [10.211802, 45.541553]}}]}
                                """)));

        wireMock.stubFor(post(urlPathEqualTo("/v2/directions/driving-hgv/json"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {"routes": [{"summary": {"distance": 312400.0, "duration": 14400.0}}]}
                                """)));

        RouteDistanceResult result = routeDistanceService.resolveDistance(
                CountryCode.AT, "6020 Innsbruck",
                CountryCode.IT, "25121 Brescia",
                null
        );

        assertThat(result.available()).isTrue();
        assertThat(result.fromCache()).isFalse();
        assertThat(result.distanceKm()).isEqualByComparingTo("312.40");
        assertThat(result.durationMinutes()).isEqualTo(240);

        wireMock.verify(2, getRequestedFor(urlPathEqualTo("/geocode/search")));
        wireMock.verify(1, postRequestedFor(urlPathEqualTo("/v2/directions/driving-hgv/json")));
    }

    @Test
    void returnsUnavailableGracefullyWhenPickupLocationNotFoundOrRoutingFails() {
        wireMock.stubFor(get(urlPathEqualTo("/geocode/search"))
                .withQueryParam("text", equalTo("99999 Nirgendwo"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {"features": []}
                                """)));

        Coordinates munichCoords = new Coordinates(new BigDecimal("48.135125"), new BigDecimal("11.581981"));

        RouteDistanceResult notFound = routeDistanceService.resolveDistance(
                CountryCode.DE, "99999 Nirgendwo",
                CountryCode.DE, "80331 München",
                munichCoords
        );

        assertThat(notFound.available()).isFalse();
        assertThat(notFound.distanceKm()).isNull();
        assertThat(notFound.message()).isNotBlank();
        wireMock.verify(0, postRequestedFor(urlPathEqualTo("/v2/directions/driving-hgv/json")));

        wireMock.stubFor(get(urlPathEqualTo("/geocode/search"))
                .withQueryParam("text", equalTo("39100 Bozen"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {"features": [{"geometry": {"coordinates": [11.354758, 46.498295]}}]}
                                """)));

        wireMock.stubFor(post(urlPathEqualTo("/v2/directions/driving-hgv/json"))
                .willReturn(aResponse().withStatus(503)));

        RouteDistanceResult apiDown = routeDistanceService.resolveDistance(
                CountryCode.IT, "39100 Bozen",
                CountryCode.DE, "80331 München",
                munichCoords
        );

        assertThat(apiDown.available()).isFalse();
        assertThat(apiDown.distanceKm()).isNull();
        assertThat(apiDown.message()).isNotBlank();
    }
}
