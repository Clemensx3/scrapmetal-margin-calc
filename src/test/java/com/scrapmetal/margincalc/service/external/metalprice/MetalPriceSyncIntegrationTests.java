package com.scrapmetal.margincalc.service.external.metalprice;

import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import com.scrapmetal.margincalc.TestcontainersConfiguration;
import com.scrapmetal.margincalc.domain.MetalPriceSnapshot;
import com.scrapmetal.margincalc.domain.MetalType;
import com.scrapmetal.margincalc.repository.MetalPriceSnapshotRepository;
import com.scrapmetal.margincalc.repository.MetalTypeRepository;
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
import java.time.Instant;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.containing;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.assertj.core.api.Assertions.assertThat;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@ActiveProfiles("test")
class MetalPriceSyncIntegrationTests {

    @RegisterExtension
    static WireMockExtension wireMock = WireMockExtension.newInstance()
            .options(wireMockConfig().dynamicPort())
            .build();

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("app.apis.metalprice.base-url", () -> wireMock.baseUrl() + "/v1");
        registry.add("app.apis.metalprice.api-key", () -> "test-metal-key");
        registry.add("app.apis.metalprice.unit", () -> "OUNCE");
        registry.add("app.apis.metalprice.fallback-enabled", () -> "false");
        registry.add("app.apis.metalprice.min-manual-refresh-interval-seconds", () -> "300");
    }

    @Autowired
    private MetalPriceSyncService metalPriceSyncService;

    @Autowired
    private MetalTypeRepository metalTypeRepository;

    @Autowired
    private MetalPriceSnapshotRepository metalPriceSnapshotRepository;

    @BeforeEach
    void setUp() {
        wireMock.resetAll();
        metalPriceSnapshotRepository.deleteAll();
        metalTypeRepository.deleteAll();
    }

    @Test
    void fetchesLiveRatesConvertsToEurPerMetricTonAndPersistsSnapshots() {
        metalTypeRepository.save(new MetalType("CU_MILLBERRY", "Kupfer Millberry", "XCU", new BigDecimal("0.9700"), true));
        metalTypeRepository.save(new MetalType("ALUMINIUM", "Aluminium Profil", "ALU", new BigDecimal("0.8500"), true));

        wireMock.stubFor(get(urlPathEqualTo("/v1/latest"))
                .withQueryParam("api_key", equalTo("test-metal-key"))
                .withQueryParam("base", equalTo("EUR"))
                .withQueryParam("currencies", containing("XCU"))
                .withQueryParam("currencies", containing("ALU"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {
                                  "success": true,
                                  "base": "EUR",
                                  "timestamp": 1764579600,
                                  "rates": {
                                    "EURXCU": 0.25089328,
                                    "ALU": 15.01019665
                                  }
                                }
                                """)));

        MetalPriceSyncResult result = metalPriceSyncService.syncConfiguredMetals();

        assertThat(result.status()).isEqualTo(MetalPriceSyncStatus.SYNCED);
        assertThat(result.savedCount()).isEqualTo(2);

        MetalPriceSnapshot copper = metalPriceSyncService.getLatestCachedPrice("XCU").orElseThrow();
        assertThat(copper.getPricePerTonEur()).isEqualByComparingTo("8850.00");
        assertThat(copper.getSource()).isEqualTo("METALPRICE_API");

        MetalPriceSnapshot aluminium = metalPriceSyncService.getLatestCachedPrice("ALU").orElseThrow();
        assertThat(aluminium.getPricePerTonEur()).isEqualByComparingTo("2350.00");
        assertThat(aluminium.getSource()).isEqualTo("METALPRICE_API");

        wireMock.verify(1, getRequestedFor(urlPathEqualTo("/v1/latest")));
    }

    @Test
    void keepsExistingCacheIntactWhenApiReturnsRateLimit429() {
        metalTypeRepository.save(new MetalType("CU_MILLBERRY", "Kupfer Millberry", "XCU", new BigDecimal("0.9700"), true));
        metalPriceSnapshotRepository.save(new MetalPriceSnapshot(
                "XCU", new BigDecimal("8700.00"), "METALPRICE_API", Instant.parse("2026-12-01T07:00:00Z")
        ));

        wireMock.stubFor(get(urlPathEqualTo("/v1/latest"))
                .willReturn(aResponse()
                        .withStatus(429)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {"success": false, "error": {"statusCode": 429, "message": "Monthly quota exceeded"}}
                                """)));

        MetalPriceSyncResult result = metalPriceSyncService.syncConfiguredMetals();

        assertThat(result.status()).isEqualTo(MetalPriceSyncStatus.FAILED);
        assertThat(result.savedCount()).isZero();
        assertThat(result.message()).isNotBlank();

        MetalPriceSnapshot cachedCopper = metalPriceSyncService.getLatestCachedPrice("XCU").orElseThrow();
        assertThat(cachedCopper.getPricePerTonEur()).isEqualByComparingTo("8700.00");
    }

    @Test
    void enforcesCooldownOnRepeatedManualSyncRequests() {
        metalTypeRepository.save(new MetalType("CU_MILLBERRY", "Kupfer Millberry", "XCU", new BigDecimal("0.9700"), true));

        wireMock.stubFor(get(urlPathEqualTo("/v1/latest"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {
                                  "success": true,
                                  "base": "EUR",
                                  "timestamp": 1764579600,
                                  "rates": {
                                    "EURXCU": 0.25089328
                                  }
                                }
                                """)));

        MetalPriceSyncResult first = metalPriceSyncService.triggerManualSync();
        MetalPriceSyncResult second = metalPriceSyncService.triggerManualSync();

        assertThat(first.status()).isEqualTo(MetalPriceSyncStatus.SYNCED);
        assertThat(second.status()).isEqualTo(MetalPriceSyncStatus.RATE_LIMITED);
        assertThat(second.savedCount()).isZero();

        wireMock.verify(1, getRequestedFor(urlPathEqualTo("/v1/latest")));
    }
}
