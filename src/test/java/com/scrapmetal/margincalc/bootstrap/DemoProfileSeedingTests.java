package com.scrapmetal.margincalc.bootstrap;

import com.scrapmetal.margincalc.TestcontainersConfiguration;
import com.scrapmetal.margincalc.domain.AppUser;
import com.scrapmetal.margincalc.domain.Buyer;
import com.scrapmetal.margincalc.domain.BuyerPrice;
import com.scrapmetal.margincalc.domain.CountryCode;
import com.scrapmetal.margincalc.domain.GlobalSettings;
import com.scrapmetal.margincalc.domain.MetalType;
import com.scrapmetal.margincalc.domain.PricingMode;
import com.scrapmetal.margincalc.domain.UserRole;
import com.scrapmetal.margincalc.repository.AppUserRepository;
import com.scrapmetal.margincalc.repository.BuyerPriceRepository;
import com.scrapmetal.margincalc.repository.BuyerRepository;
import com.scrapmetal.margincalc.repository.DealCalculationRepository;
import com.scrapmetal.margincalc.repository.GlobalSettingsRepository;
import com.scrapmetal.margincalc.repository.MetalPriceSnapshotRepository;
import com.scrapmetal.margincalc.repository.MetalTypeRepository;
import com.scrapmetal.margincalc.repository.TollRuleRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@ActiveProfiles("demo")
class DemoProfileSeedingTests {

    @Autowired
    private DemoDataSeeder demoDataSeeder;

    @Autowired
    private AppUserRepository appUserRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private BuyerRepository buyerRepository;

    @Autowired
    private MetalTypeRepository metalTypeRepository;

    @Autowired
    private BuyerPriceRepository buyerPriceRepository;

    @Autowired
    private MetalPriceSnapshotRepository metalPriceSnapshotRepository;

    @Autowired
    private GlobalSettingsRepository globalSettingsRepository;

    @Autowired
    private TollRuleRepository tollRuleRepository;

    @Autowired
    private DealCalculationRepository dealCalculationRepository;

    @Test
    void seedsDemoAdminUserWithBcryptHashedPassword() {
        AppUser demoUser = appUserRepository.findByUsername("demo").orElseThrow();
        assertThat(demoUser.getRole()).isEqualTo(UserRole.ADMIN);
        assertThat(demoUser.isEnabled()).isTrue();
        assertThat(demoUser.getPasswordHash()).isNotEqualTo("demo123");
        assertThat(demoUser.getPasswordHash()).startsWith("$2");
        assertThat(passwordEncoder.matches("demo123", demoUser.getPasswordHash())).isTrue();
    }

    @Test
    void seedsRealisticCrossBorderMasterDataAndFallbackPrices() {
        List<Buyer> buyers = buyerRepository.findByActiveTrueOrderByCountryCodeAscNameAsc();
        assertThat(buyers).extracting(Buyer::getCountryCode)
                .contains(CountryCode.DE, CountryCode.AT, CountryCode.IT);
        assertThat(buyers).allSatisfy(buyer -> {
            assertThat(buyer.getLatitude()).isNotNull();
            assertThat(buyer.getLongitude()).isNotNull();
        });

        List<MetalType> metals = metalTypeRepository.findByActiveTrueOrderByNameAsc();
        assertThat(metals).extracting(MetalType::getCode)
                .contains("CU_MILLBERRY", "CU_RAFF", "CABLE_SCRAP", "BRASS");

        MetalType cableScrap = metalTypeRepository.findByCode("CABLE_SCRAP").orElseThrow();
        assertThat(cableScrap.getExchangeSymbol()).isEqualTo("XCU");
        assertThat(cableScrap.getDefaultExchangeFactor()).isBetween(
                java.math.BigDecimal.valueOf(0.30),
                java.math.BigDecimal.valueOf(0.60)
        );

        List<BuyerPrice> prices = buyerPriceRepository.findAll();
        assertThat(prices).extracting(BuyerPrice::getPricingMode)
                .contains(PricingMode.FIXED_PRICE, PricingMode.EXCHANGE_OFFSET, PricingMode.EXCHANGE_FACTOR);

        assertThat(metalPriceSnapshotRepository.findTopBySymbolOrderByFetchedAtDesc("XCU")).isPresent();

        GlobalSettings settings = globalSettingsRepository.findById(GlobalSettings.SINGLETON_ID).orElseThrow();
        assertThat(settings.isDefaultRoundTrip()).isTrue();
        assertThat(settings.getTruckCostPerKmEur()).isPositive();

        assertThat(tollRuleRepository.findByOriginCountryAndDestinationCountry(CountryCode.IT, CountryCode.DE)).isPresent();
        assertThat(tollRuleRepository.findByOriginCountryAndDestinationCountry(CountryCode.AT, CountryCode.DE)).isPresent();
        assertThat(tollRuleRepository.findByOriginCountryAndDestinationCountry(CountryCode.IT, CountryCode.AT)).isPresent();

        assertThat(dealCalculationRepository.findAllByOrderByCreatedAtDesc()).isNotEmpty();
    }

    @Test
    void demoDataSeederIsIdempotentAcrossRestarts() {
        long userCountBefore = appUserRepository.count();
        long buyerCountBefore = buyerRepository.count();
        long metalCountBefore = metalTypeRepository.count();
        long priceCountBefore = buyerPriceRepository.count();
        long snapshotCountBefore = metalPriceSnapshotRepository.count();
        long tollCountBefore = tollRuleRepository.count();
        long dealCountBefore = dealCalculationRepository.count();

        demoDataSeeder.run(new DefaultApplicationArguments());

        assertThat(appUserRepository.count()).isEqualTo(userCountBefore);
        assertThat(buyerRepository.count()).isEqualTo(buyerCountBefore);
        assertThat(metalTypeRepository.count()).isEqualTo(metalCountBefore);
        assertThat(buyerPriceRepository.count()).isEqualTo(priceCountBefore);
        assertThat(metalPriceSnapshotRepository.count()).isEqualTo(snapshotCountBefore);
        assertThat(tollRuleRepository.count()).isEqualTo(tollCountBefore);
        assertThat(dealCalculationRepository.count()).isEqualTo(dealCountBefore);
    }
}
