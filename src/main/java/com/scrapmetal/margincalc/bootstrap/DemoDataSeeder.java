package com.scrapmetal.margincalc.bootstrap;

import com.scrapmetal.margincalc.config.AppProperties;
import com.scrapmetal.margincalc.domain.AppUser;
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
import com.scrapmetal.margincalc.domain.TollRule;
import com.scrapmetal.margincalc.domain.TransportMode;
import com.scrapmetal.margincalc.domain.UserRole;
import com.scrapmetal.margincalc.repository.AppUserRepository;
import com.scrapmetal.margincalc.repository.BuyerPriceRepository;
import com.scrapmetal.margincalc.repository.BuyerRepository;
import com.scrapmetal.margincalc.repository.DealCalculationRepository;
import com.scrapmetal.margincalc.repository.GlobalSettingsRepository;
import com.scrapmetal.margincalc.repository.MetalPriceSnapshotRepository;
import com.scrapmetal.margincalc.repository.MetalTypeRepository;
import com.scrapmetal.margincalc.repository.TollRuleRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Component
@Profile("demo")
public class DemoDataSeeder implements ApplicationRunner {

    private final AppProperties appProperties;
    private final PasswordEncoder passwordEncoder;
    private final AppUserRepository appUserRepository;
    private final MetalTypeRepository metalTypeRepository;
    private final BuyerRepository buyerRepository;
    private final BuyerPriceRepository buyerPriceRepository;
    private final MetalPriceSnapshotRepository metalPriceSnapshotRepository;
    private final GlobalSettingsRepository globalSettingsRepository;
    private final TollRuleRepository tollRuleRepository;
    private final DealCalculationRepository dealCalculationRepository;

    public DemoDataSeeder(
            AppProperties appProperties,
            PasswordEncoder passwordEncoder,
            AppUserRepository appUserRepository,
            MetalTypeRepository metalTypeRepository,
            BuyerRepository buyerRepository,
            BuyerPriceRepository buyerPriceRepository,
            MetalPriceSnapshotRepository metalPriceSnapshotRepository,
            GlobalSettingsRepository globalSettingsRepository,
            TollRuleRepository tollRuleRepository,
            DealCalculationRepository dealCalculationRepository
    ) {
        this.appProperties = appProperties;
        this.passwordEncoder = passwordEncoder;
        this.appUserRepository = appUserRepository;
        this.metalTypeRepository = metalTypeRepository;
        this.buyerRepository = buyerRepository;
        this.buyerPriceRepository = buyerPriceRepository;
        this.metalPriceSnapshotRepository = metalPriceSnapshotRepository;
        this.globalSettingsRepository = globalSettingsRepository;
        this.tollRuleRepository = tollRuleRepository;
        this.dealCalculationRepository = dealCalculationRepository;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        seedDemoUser();
        seedGlobalSettings();
        seedTollRules();
        seedFallbackExchangeSnapshots();

        MetalType millberry = ensureMetalType("CU_MILLBERRY", "Kupfer Millberry", "XCU", new BigDecimal("0.9700"));
        MetalType raff = ensureMetalType("CU_RAFF", "Kupfer Raff", "XCU", new BigDecimal("0.9000"));
        MetalType cableScrap = ensureMetalType("CABLE_SCRAP", "Kabelschrott (ca. 45% Cu)", "XCU", new BigDecimal("0.4500"));
        MetalType brass = ensureMetalType("BRASS", "Messing (MS58)", "XCU", new BigDecimal("0.6200"));
        MetalType aluminium = ensureMetalType("ALUMINIUM", "Aluminium Profil", "ALU", new BigDecimal("0.8500"));

        Buyer munich = ensureBuyer(
                "Muster Schmelzwerk München GmbH",
                CountryCode.DE, "80331", "München",
                new BigDecimal("48.135125"), new BigDecimal("11.581981"),
                "Demo-Schmelzwerk Süddeutschland"
        );
        Buyer innsbruck = ensureBuyer(
                "Alpen Metallhandel Innsbruck GmbH",
                CountryCode.AT, "6020", "Innsbruck",
                new BigDecimal("47.269212"), new BigDecimal("11.404102"),
                "Demo-Großhändler Tirol"
        );
        Buyer brescia = ensureBuyer(
                "Acciaieria Demo Brescia S.r.l.",
                CountryCode.IT, "25121", "Brescia",
                new BigDecimal("45.541553"), new BigDecimal("10.211802"),
                "Demo-Schmelzwerk Norditalien"
        );

        ensureBuyerPrice(munich, millberry, BuyerPrice.exchangeOffset(munich, millberry, new BigDecimal("-220.00")));
        ensureBuyerPrice(munich, cableScrap, BuyerPrice.exchangeFactor(munich, cableScrap, new BigDecimal("0.4600")));
        ensureBuyerPrice(munich, brass, BuyerPrice.fixedPrice(munich, brass, new BigDecimal("5450.00")));

        ensureBuyerPrice(innsbruck, millberry, BuyerPrice.fixedPrice(innsbruck, millberry, new BigDecimal("8420.00")));
        ensureBuyerPrice(innsbruck, raff, BuyerPrice.exchangeOffset(innsbruck, raff, new BigDecimal("-650.00")));

        ensureBuyerPrice(brescia, millberry, BuyerPrice.exchangeOffset(brescia, millberry, new BigDecimal("-180.00")));
        ensureBuyerPrice(brescia, cableScrap, BuyerPrice.fixedPrice(brescia, cableScrap, new BigDecimal("3950.00")));
        ensureBuyerPrice(brescia, aluminium, BuyerPrice.fixedPrice(brescia, aluminium, new BigDecimal("1980.00")));

        seedSampleDeals(munich, brescia, millberry, cableScrap);
    }

    private void seedDemoUser() {
        String username = appProperties.admin().username();
        String password = appProperties.admin().password();
        if (!appUserRepository.existsByUsername(username)) {
            appUserRepository.save(new AppUser(
                    username,
                    passwordEncoder.encode(password),
                    UserRole.ADMIN,
                    true
            ));
        }
    }

    private void seedGlobalSettings() {
        if (!globalSettingsRepository.existsById(GlobalSettings.SINGLETON_ID)) {
            globalSettingsRepository.save(new GlobalSettings(
                    new BigDecimal("1.85"),
                    true,
                    MarginMode.PERCENT_OF_REVENUE,
                    new BigDecimal("8.00")
            ));
        }
    }

    private void seedTollRules() {
        ensureTollRule(CountryCode.IT, CountryCode.DE, new BigDecimal("195.00"), "Brenner-Transit, AT-GO-Box & DE-LKW-Maut");
        ensureTollRule(CountryCode.DE, CountryCode.IT, new BigDecimal("195.00"), "DE-LKW-Maut, Brenner-Transit & IT-Autostrada");
        ensureTollRule(CountryCode.IT, CountryCode.AT, new BigDecimal("125.00"), "Brenner-Maut & IT-Autostrada");
        ensureTollRule(CountryCode.AT, CountryCode.IT, new BigDecimal("125.00"), "Brenner-Maut & IT-Autostrada");
        ensureTollRule(CountryCode.AT, CountryCode.DE, new BigDecimal("85.00"), "AT-GO-Box & DE-LKW-Maut");
        ensureTollRule(CountryCode.DE, CountryCode.AT, new BigDecimal("85.00"), "DE-LKW-Maut & AT-GO-Box");
        ensureTollRule(CountryCode.DE, CountryCode.DE, new BigDecimal("65.00"), "DE-LKW-Maut Pauschale");
        ensureTollRule(CountryCode.AT, CountryCode.AT, new BigDecimal("45.00"), "AT-GO-Box Pauschale");
        ensureTollRule(CountryCode.IT, CountryCode.IT, new BigDecimal("70.00"), "IT-Autostrada Pauschale");
    }

    private void seedFallbackExchangeSnapshots() {
        Instant now = Instant.now();
        ensureSnapshot("XCU", new BigDecimal("8850.00"), now);
        ensureSnapshot("ALU", new BigDecimal("2350.00"), now);
    }

    private void ensureSnapshot(String symbol, BigDecimal pricePerTonEur, Instant fetchedAt) {
        if (metalPriceSnapshotRepository.findTopBySymbolOrderByFetchedAtDesc(symbol).isEmpty()) {
            metalPriceSnapshotRepository.save(new MetalPriceSnapshot(symbol, pricePerTonEur, "DEMO_FALLBACK", fetchedAt));
        }
    }

    private MetalType ensureMetalType(String code, String name, String exchangeSymbol, BigDecimal defaultFactor) {
        return metalTypeRepository.findByCode(code)
                .orElseGet(() -> metalTypeRepository.save(new MetalType(code, name, exchangeSymbol, defaultFactor, true)));
    }

    private Buyer ensureBuyer(
            String name,
            CountryCode countryCode,
            String postalCode,
            String city,
            BigDecimal latitude,
            BigDecimal longitude,
            String notes
    ) {
        return buyerRepository.findByNameAndCountryCodeAndCity(name, countryCode, city)
                .orElseGet(() -> buyerRepository.save(
                        new Buyer(name, countryCode, postalCode, city, latitude, longitude, notes, true)
                ));
    }

    private void ensureBuyerPrice(Buyer buyer, MetalType metalType, BuyerPrice candidate) {
        if (buyerPriceRepository.findByBuyerIdAndMetalTypeId(buyer.getId(), metalType.getId()).isEmpty()) {
            buyerPriceRepository.save(candidate);
        }
    }

    private void ensureTollRule(CountryCode origin, CountryCode destination, BigDecimal tollEur, String description) {
        if (tollRuleRepository.findByOriginCountryAndDestinationCountry(origin, destination).isEmpty()) {
            tollRuleRepository.save(new TollRule(origin, destination, tollEur, description));
        }
    }

    private void seedSampleDeals(Buyer munich, Buyer brescia, MetalType millberry, MetalType cableScrap) {
        if (dealCalculationRepository.count() > 0) {
            return;
        }

        Instant now = Instant.now();
        dealCalculationRepository.save(DealCalculation.builder()
                .createdAt(now.minus(1, ChronoUnit.DAYS))
                .originCountry(CountryCode.IT)
                .pickupLocation("39100 Bozen")
                .destinationCountry(CountryCode.DE)
                .buyer(munich)
                .buyerNameSnapshot(munich.getName())
                .metalType(millberry)
                .metalNameSnapshot(millberry.getName())
                .weightTons(new BigDecimal("8.500"))
                .qualityDeductionType(DeductionType.PERCENT)
                .qualityDeductionValue(new BigDecimal("2.00"))
                .transportMode(TransportMode.OWN_TRUCK)
                .distanceKm(new BigDecimal("285.00"))
                .roundTrip(true)
                .transportCostEur(new BigDecimal("1054.50"))
                .tollCostEur(new BigDecimal("195.00"))
                .targetMarginMode(MarginMode.PERCENT_OF_REVENUE)
                .targetMarginValue(new BigDecimal("8.00"))
                .effectiveSellPricePerTonEur(new BigDecimal("8457.40"))
                .netRevenueEur(new BigDecimal("71887.90"))
                .maxPurchasePricePerTonEur(new BigDecimal("7633.81"))
                .maxPurchasePriceTotalEur(new BigDecimal("64887.37"))
                .offeredPurchasePricePerTonEur(new BigDecimal("7600.00"))
                .expectedNetProfitEur(new BigDecimal("6038.40"))
                .crossBorder(true)
                .status(DealStatus.OPEN)
                .notes("Demo-Baustelle Bozen Industriezone")
                .build());

        dealCalculationRepository.save(DealCalculation.builder()
                .createdAt(now.minus(3, ChronoUnit.DAYS))
                .originCountry(CountryCode.AT)
                .pickupLocation("6330 Kufstein")
                .destinationCountry(CountryCode.IT)
                .buyer(brescia)
                .buyerNameSnapshot(brescia.getName())
                .metalType(cableScrap)
                .metalNameSnapshot(cableScrap.getName())
                .weightTons(new BigDecimal("12.000"))
                .qualityDeductionType(DeductionType.EUR_PER_TON)
                .qualityDeductionValue(new BigDecimal("100.00"))
                .transportMode(TransportMode.FREIGHT_FORWARDER)
                .distanceKm(null)
                .roundTrip(false)
                .transportCostEur(new BigDecimal("950.00"))
                .tollCostEur(new BigDecimal("125.00"))
                .targetMarginMode(MarginMode.EUR_TOTAL)
                .targetMarginValue(new BigDecimal("3000.00"))
                .effectiveSellPricePerTonEur(new BigDecimal("3850.00"))
                .netRevenueEur(new BigDecimal("46200.00"))
                .maxPurchasePricePerTonEur(new BigDecimal("3510.42"))
                .maxPurchasePriceTotalEur(new BigDecimal("42125.00"))
                .offeredPurchasePricePerTonEur(new BigDecimal("3450.00"))
                .expectedNetProfitEur(new BigDecimal("3725.00"))
                .crossBorder(true)
                .status(DealStatus.PURCHASED)
                .notes("Demo-Rückbau Gewerbehalle Kufstein")
                .build());
    }
}
