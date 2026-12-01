package com.scrapmetal.margincalc.repository;

import com.scrapmetal.margincalc.TestcontainersConfiguration;
import com.scrapmetal.margincalc.domain.Buyer;
import com.scrapmetal.margincalc.domain.BuyerPrice;
import com.scrapmetal.margincalc.domain.CountryCode;
import com.scrapmetal.margincalc.domain.DealCalculation;
import com.scrapmetal.margincalc.domain.DealStatus;
import com.scrapmetal.margincalc.domain.DeductionType;
import com.scrapmetal.margincalc.domain.GlobalSettings;
import com.scrapmetal.margincalc.domain.MarginMode;
import com.scrapmetal.margincalc.domain.MetalPriceSnapshot;
import com.scrapmetal.margincalc.domain.MetalType;
import com.scrapmetal.margincalc.domain.PricingMode;
import com.scrapmetal.margincalc.domain.TollRule;
import com.scrapmetal.margincalc.domain.TransportMode;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class DomainRepositoryIntegrationTests {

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
    void persistsAndQueriesActiveBuyersAcrossCountries() {
        Buyer munich = buyerRepository.saveAndFlush(new Buyer(
                "Schmelzwerk Nord GmbH", CountryCode.DE, "80331", "München",
                new BigDecimal("48.135125"), new BigDecimal("11.581981"), "Hauptabnehmer DE", true
        ));
        Buyer brescia = buyerRepository.saveAndFlush(new Buyer(
                "Fonderia Test S.r.l.", CountryCode.IT, "25121", "Brescia",
                new BigDecimal("45.541553"), new BigDecimal("10.211802"), null, true
        ));
        buyerRepository.saveAndFlush(new Buyer(
                "Inaktiver Händler AG", CountryCode.AT, "6020", "Innsbruck",
                null, null, "Archiviert", false
        ));

        List<Buyer> activeBuyers = buyerRepository.findByActiveTrueOrderByCountryCodeAscNameAsc();
        assertThat(activeBuyers)
                .extracting(Buyer::getName)
                .containsExactly("Schmelzwerk Nord GmbH", "Fonderia Test S.r.l.");

        List<Buyer> italianBuyers = buyerRepository.findByCountryCodeAndActiveTrueOrderByNameAsc(CountryCode.IT);
        assertThat(italianBuyers).hasSize(1);
        assertThat(italianBuyers.getFirst().getId()).isEqualTo(brescia.getId());
        assertThat(munich.getLatitude()).isEqualByComparingTo("48.135125");
    }

    @Test
    void rejectsDuplicateBuyerInSameCountryAndCity() {
        buyerRepository.saveAndFlush(new Buyer(
                "Metallwerk Süd GmbH", CountryCode.DE, "80331", "München",
                null, null, null, true
        ));

        Buyer duplicate = new Buyer(
                "Metallwerk Süd GmbH", CountryCode.DE, "80335", "München",
                null, null, null, true
        );

        assertThatThrownBy(() -> buyerRepository.saveAndFlush(duplicate))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void persistsMetalTypesAndBuyerPricesForAllPricingModes() {
        Buyer buyer = buyerRepository.saveAndFlush(new Buyer(
                "Alpen Metall GmbH", CountryCode.AT, "6020", "Innsbruck",
                new BigDecimal("47.269212"), new BigDecimal("11.404102"), null, true
        ));

        MetalType millberry = metalTypeRepository.saveAndFlush(new MetalType(
                "CU_MILLBERRY_TEST", "Kupfer Millberry Test", "XCU", new BigDecimal("0.9700"), true
        ));
        MetalType cable = metalTypeRepository.saveAndFlush(new MetalType(
                "CABLE_TEST", "Kabelschrott Test", "XCU", new BigDecimal("0.4500"), true
        ));
        MetalType brass = metalTypeRepository.saveAndFlush(new MetalType(
                "BRASS_TEST", "Messing Test", "XCU", new BigDecimal("0.6200"), true
        ));

        buyerPriceRepository.saveAndFlush(BuyerPrice.exchangeOffset(buyer, millberry, new BigDecimal("-220.00")));
        buyerPriceRepository.saveAndFlush(BuyerPrice.exchangeFactor(buyer, cable, new BigDecimal("0.4750")));
        buyerPriceRepository.saveAndFlush(BuyerPrice.fixedPrice(buyer, brass, new BigDecimal("5480.50")));

        BuyerPrice loadedOffset = buyerPriceRepository.findByBuyerIdAndMetalTypeId(buyer.getId(), millberry.getId()).orElseThrow();
        assertThat(loadedOffset.getPricingMode()).isEqualTo(PricingMode.EXCHANGE_OFFSET);
        assertThat(loadedOffset.getExchangeOffsetEurPerTon()).isEqualByComparingTo("-220.00");

        BuyerPrice loadedFactor = buyerPriceRepository.findByBuyerIdAndMetalTypeId(buyer.getId(), cable.getId()).orElseThrow();
        assertThat(loadedFactor.getPricingMode()).isEqualTo(PricingMode.EXCHANGE_FACTOR);
        assertThat(loadedFactor.getExchangeFactor()).isEqualByComparingTo("0.4750");

        BuyerPrice loadedFixed = buyerPriceRepository.findByBuyerIdAndMetalTypeId(buyer.getId(), brass.getId()).orElseThrow();
        assertThat(loadedFixed.getPricingMode()).isEqualTo(PricingMode.FIXED_PRICE);
        assertThat(loadedFixed.getFixedPricePerTonEur()).isEqualByComparingTo("5480.50");

        assertThat(buyerPriceRepository.findByBuyerId(buyer.getId())).hasSize(3);
    }

    @Test
    void rejectsDuplicateBuyerPriceForSameBuyerAndMetalType() {
        Buyer buyer = buyerRepository.saveAndFlush(new Buyer(
                "Hütte Wien GmbH", CountryCode.AT, "1010", "Wien",
                null, null, null, true
        ));
        MetalType copper = metalTypeRepository.saveAndFlush(new MetalType(
                "CU_DUP_TEST", "Kupfer Dup Test", "XCU", new BigDecimal("0.9500"), true
        ));

        buyerPriceRepository.saveAndFlush(BuyerPrice.fixedPrice(buyer, copper, new BigDecimal("8200.00")));

        BuyerPrice duplicate = BuyerPrice.exchangeOffset(buyer, copper, new BigDecimal("-300.00"));
        assertThatThrownBy(() -> buyerPriceRepository.saveAndFlush(duplicate))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void retrievesLatestMetalPriceSnapshotBySymbol() {
        Instant older = Instant.parse("2026-12-01T07:00:00Z");
        Instant newer = Instant.parse("2026-12-01T14:00:00Z");

        metalPriceSnapshotRepository.saveAndFlush(new MetalPriceSnapshot(
                "XCU", new BigDecimal("8700.00"), "METALPRICE_API", older
        ));
        metalPriceSnapshotRepository.saveAndFlush(new MetalPriceSnapshot(
                "XCU", new BigDecimal("8910.25"), "METALPRICE_API", newer
        ));
        metalPriceSnapshotRepository.saveAndFlush(new MetalPriceSnapshot(
                "ALU", new BigDecimal("2320.00"), "METALPRICE_API", older
        ));

        MetalPriceSnapshot latestCopper = metalPriceSnapshotRepository
                .findTopBySymbolOrderByFetchedAtDesc("XCU")
                .orElseThrow();
        assertThat(latestCopper.getPricePerTonEur()).isEqualByComparingTo("8910.25");
        assertThat(latestCopper.getFetchedAt()).isEqualTo(newer);
    }

    @Test
    void persistsGlobalSettingsSingletonAndCountryPairTollRules() {
        GlobalSettings savedSettings = globalSettingsRepository.saveAndFlush(new GlobalSettings(
                new BigDecimal("1.90"), true, MarginMode.PERCENT_OF_REVENUE, new BigDecimal("8.50")
        ));
        assertThat(savedSettings.getId()).isEqualTo(GlobalSettings.SINGLETON_ID);
        assertThat(globalSettingsRepository.findById(GlobalSettings.SINGLETON_ID))
                .isPresent()
                .get()
                .satisfies(settings -> {
                    assertThat(settings.getTruckCostPerKmEur()).isEqualByComparingTo("1.90");
                    assertThat(settings.isDefaultRoundTrip()).isTrue();
                    assertThat(settings.getDefaultMinMarginMode()).isEqualTo(MarginMode.PERCENT_OF_REVENUE);
                    assertThat(settings.getDefaultMinMarginValue()).isEqualByComparingTo("8.50");
                });

        tollRuleRepository.saveAndFlush(new TollRule(
                CountryCode.IT, CountryCode.DE, new BigDecimal("195.00"), "Brenner & DE-Maut"
        ));
        tollRuleRepository.saveAndFlush(new TollRule(
                CountryCode.AT, CountryCode.DE, new BigDecimal("85.00"), "GO-Box & DE-Maut"
        ));

        TollRule itToDe = tollRuleRepository
                .findByOriginCountryAndDestinationCountry(CountryCode.IT, CountryCode.DE)
                .orElseThrow();
        assertThat(itToDe.getTollEur()).isEqualByComparingTo("195.00");
        assertThat(itToDe.getDescription()).isEqualTo("Brenner & DE-Maut");
    }

    @Test
    void rejectsDuplicateTollRuleForSameCountryPair() {
        tollRuleRepository.saveAndFlush(new TollRule(
                CountryCode.IT, CountryCode.AT, new BigDecimal("120.00"), "Brenner"
        ));

        TollRule duplicate = new TollRule(
                CountryCode.IT, CountryCode.AT, new BigDecimal("130.00"), "Duplicate Brenner"
        );
        assertThatThrownBy(() -> tollRuleRepository.saveAndFlush(duplicate))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void persistsAndQueriesDealCalculationsOrderedByNewestFirst() {
        Buyer buyer = buyerRepository.saveAndFlush(new Buyer(
                "Schmelzwerk München GmbH", CountryCode.DE, "80331", "München",
                null, null, null, true
        ));
        MetalType millberry = metalTypeRepository.saveAndFlush(new MetalType(
                "CU_DEAL_TEST", "Kupfer Millberry", "XCU", new BigDecimal("0.9700"), true
        ));

        DealCalculation olderDeal = dealCalculationRepository.saveAndFlush(DealCalculation.builder()
                .createdAt(Instant.parse("2026-12-01T08:00:00Z"))
                .originCountry(CountryCode.DE)
                .pickupLocation("86150 Augsburg")
                .destinationCountry(CountryCode.DE)
                .buyer(buyer)
                .buyerNameSnapshot(buyer.getName())
                .metalType(millberry)
                .metalNameSnapshot(millberry.getName())
                .weightTons(new BigDecimal("4.500"))
                .qualityDeductionType(DeductionType.PERCENT)
                .qualityDeductionValue(new BigDecimal("2.00"))
                .transportMode(TransportMode.OWN_TRUCK)
                .distanceKm(new BigDecimal("80.00"))
                .roundTrip(true)
                .transportCostEur(new BigDecimal("296.00"))
                .tollCostEur(new BigDecimal("40.00"))
                .targetMarginMode(MarginMode.EUR_TOTAL)
                .targetMarginValue(new BigDecimal("1500.00"))
                .effectiveSellPricePerTonEur(new BigDecimal("8400.00"))
                .netRevenueEur(new BigDecimal("37800.00"))
                .maxPurchasePricePerTonEur(new BigDecimal("7992.00"))
                .maxPurchasePriceTotalEur(new BigDecimal("35964.00"))
                .offeredPurchasePricePerTonEur(new BigDecimal("7900.00"))
                .expectedNetProfitEur(new BigDecimal("1914.00"))
                .crossBorder(false)
                .status(DealStatus.PURCHASED)
                .notes("Industriepark Augsburg")
                .build());

        DealCalculation newerDeal = dealCalculationRepository.saveAndFlush(DealCalculation.builder()
                .createdAt(Instant.parse("2026-12-01T11:30:00Z"))
                .originCountry(CountryCode.IT)
                .pickupLocation("39100 Bozen")
                .destinationCountry(CountryCode.DE)
                .buyer(buyer)
                .buyerNameSnapshot(buyer.getName())
                .metalType(millberry)
                .metalNameSnapshot(millberry.getName())
                .weightTons(new BigDecimal("10.000"))
                .qualityDeductionType(DeductionType.EUR_PER_TON)
                .qualityDeductionValue(new BigDecimal("150.00"))
                .transportMode(TransportMode.OWN_TRUCK)
                .distanceKm(new BigDecimal("285.00"))
                .roundTrip(true)
                .transportCostEur(new BigDecimal("1054.50"))
                .tollCostEur(new BigDecimal("195.00"))
                .targetMarginMode(MarginMode.PERCENT_OF_REVENUE)
                .targetMarginValue(new BigDecimal("8.00"))
                .effectiveSellPricePerTonEur(new BigDecimal("8450.00"))
                .netRevenueEur(new BigDecimal("84500.00"))
                .maxPurchasePricePerTonEur(new BigDecimal("7649.05"))
                .maxPurchasePriceTotalEur(new BigDecimal("76490.50"))
                .offeredPurchasePricePerTonEur(new BigDecimal("7600.00"))
                .expectedNetProfitEur(new BigDecimal("7250.50"))
                .crossBorder(true)
                .status(DealStatus.OPEN)
                .notes("Baustelle Bozen Süd - Rückruf 16 Uhr")
                .build());

        List<DealCalculation> allDeals = dealCalculationRepository.findAllByOrderByCreatedAtDesc();
        assertThat(allDeals)
                .extracting(DealCalculation::getId)
                .containsExactly(newerDeal.getId(), olderDeal.getId());

        List<DealCalculation> openDeals = dealCalculationRepository.findByStatusOrderByCreatedAtDesc(DealStatus.OPEN);
        assertThat(openDeals).hasSize(1);
        assertThat(openDeals.getFirst().isCrossBorder()).isTrue();
        assertThat(openDeals.getFirst().getOfferedPurchasePricePerTonEur()).isEqualByComparingTo("7600.00");
        assertThat(openDeals.getFirst().getNotes()).contains("Bozen Süd");
    }
}
