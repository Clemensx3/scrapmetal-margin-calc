package com.scrapmetal.margincalc.service.external;

import com.scrapmetal.margincalc.TestcontainersConfiguration;
import com.scrapmetal.margincalc.domain.CountryCode;
import com.scrapmetal.margincalc.service.external.metalprice.MetalPriceSyncResult;
import com.scrapmetal.margincalc.service.external.metalprice.MetalPriceSyncService;
import com.scrapmetal.margincalc.service.external.metalprice.MetalPriceSyncStatus;
import com.scrapmetal.margincalc.service.external.routing.Coordinates;
import com.scrapmetal.margincalc.service.external.routing.RouteDistanceResult;
import com.scrapmetal.margincalc.service.external.routing.RouteDistanceService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

@Import(TestcontainersConfiguration.class)
@SpringBootTest(properties = {
        "app.apis.metalprice.api-key=",
        "app.apis.openrouteservice.api-key="
})
@ActiveProfiles("demo")
class ExternalApiFallbackWithoutKeysTests {

    @Autowired
    private MetalPriceSyncService metalPriceSyncService;

    @Autowired
    private RouteDistanceService routeDistanceService;

    @Test
    void demoProfileUsesCachedFallbackPricesAndManualDistanceFallbackWhenApiKeysAreMissing() {
        MetalPriceSyncResult syncResult = metalPriceSyncService.syncConfiguredMetals();
        assertThat(syncResult.status()).isEqualTo(MetalPriceSyncStatus.FALLBACK_USED);
        assertThat(metalPriceSyncService.getLatestCachedPrice("XCU")).isPresent();

        RouteDistanceResult routeResult = routeDistanceService.resolveDistance(
                CountryCode.IT, "39100 Bozen",
                CountryCode.DE, "80331 München",
                new Coordinates(new BigDecimal("48.135125"), new BigDecimal("11.581981"))
        );
        assertThat(routeResult.available()).isFalse();
        assertThat(routeResult.distanceKm()).isNull();
        assertThat(routeResult.message()).isNotBlank();
    }
}
