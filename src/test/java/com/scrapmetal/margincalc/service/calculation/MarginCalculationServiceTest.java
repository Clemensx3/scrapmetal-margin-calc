package com.scrapmetal.margincalc.service.calculation;

import com.scrapmetal.margincalc.domain.CountryCode;
import com.scrapmetal.margincalc.domain.DeductionType;
import com.scrapmetal.margincalc.domain.MarginMode;
import com.scrapmetal.margincalc.domain.TransportMode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MarginCalculationServiceTest {

    private MarginCalculationService service;

    @BeforeEach
    void setUp() {
        service = new MarginCalculationService();
    }

    @Test
    void calculatesCrossBorderOwnTruckRoundTripWithExchangeOffsetAndPercentDeduction() {
        MarginCalculationRequest request = MarginCalculationRequest.builder()
                .originCountry(CountryCode.IT)
                .destinationCountry(CountryCode.DE)
                .weightTons(new BigDecimal("8.500"))
                .priceInput(PriceInput.exchangeOffsetBuyerPrice(
                        new BigDecimal("8850.00"),
                        new BigDecimal("-220.00")
                ))
                .qualityDeductionType(DeductionType.PERCENT)
                .qualityDeductionValue(new BigDecimal("2.00"))
                .transportMode(TransportMode.OWN_TRUCK)
                .distanceKm(new BigDecimal("285.00"))
                .roundTrip(true)
                .truckCostPerKmEur(new BigDecimal("1.85"))
                .tollCostEur(new BigDecimal("195.00"))
                .targetMarginMode(MarginMode.PERCENT_OF_REVENUE)
                .targetMarginValue(new BigDecimal("8.00"))
                .build();

        MarginCalculationResult result = service.calculate(request);

        assertThat(result.sellPriceSource()).isEqualTo(SellPriceSource.BUYER_EXCHANGE_OFFSET);
        assertThat(result.baseSellPricePerTonEur()).isEqualByComparingTo("8630.00");
        assertThat(result.qualityDeductionEurPerTon()).isEqualByComparingTo("172.60");
        assertThat(result.effectiveSellPricePerTonEur()).isEqualByComparingTo("8457.40");
        assertThat(result.netRevenueEur()).isEqualByComparingTo("71887.90");
        assertThat(result.effectiveDistanceKm()).isEqualByComparingTo("570.00");
        assertThat(result.transportCostEur()).isEqualByComparingTo("1054.50");
        assertThat(result.tollCostEur()).isEqualByComparingTo("195.00");
        assertThat(result.totalLogisticsCostEur()).isEqualByComparingTo("1249.50");
        assertThat(result.targetMarginEur()).isEqualByComparingTo("5751.03");
        assertThat(result.maxPurchasePriceTotalEur()).isEqualByComparingTo("64887.37");
        assertThat(result.maxPurchasePricePerTonEur()).isEqualByComparingTo("7633.81");
        assertThat(result.plannedPurchaseTotalEur()).isNull();
        assertThat(result.actualNetProfitEur()).isNull();
        assertThat(result.actualNetMarginPercent()).isNull();
        assertThat(result.meetsTargetMargin()).isNull();
        assertThat(result.expectedNetProfitEur()).isEqualByComparingTo("5751.03");
        assertThat(result.economicallyViable()).isTrue();
        assertThat(result.crossBorder()).isTrue();
        assertThat(result.complianceNotice())
                .isEqualTo("EU-B2B Reverse Charge & Transportdokumente CMR / Anhang VII beachten");
    }

    @Test
    void calculatesFreightForwarderWithExchangeFactorFallbackAndEurPerTonDeduction() {
        MarginCalculationRequest request = MarginCalculationRequest.builder()
                .originCountry(CountryCode.AT)
                .destinationCountry(CountryCode.IT)
                .weightTons(new BigDecimal("12.000"))
                .priceInput(PriceInput.exchangeFactorBuyerPrice(
                        new BigDecimal("8850.00"),
                        null,
                        new BigDecimal("0.4500")
                ))
                .qualityDeductionType(DeductionType.EUR_PER_TON)
                .qualityDeductionValue(new BigDecimal("100.00"))
                .transportMode(TransportMode.FREIGHT_FORWARDER)
                .freightForwarderFlatCostEur(new BigDecimal("950.00"))
                .tollCostEur(new BigDecimal("125.00"))
                .targetMarginMode(MarginMode.EUR_TOTAL)
                .targetMarginValue(new BigDecimal("3000.00"))
                .build();

        MarginCalculationResult result = service.calculate(request);

        assertThat(result.sellPriceSource()).isEqualTo(SellPriceSource.BUYER_EXCHANGE_FACTOR);
        assertThat(result.baseSellPricePerTonEur()).isEqualByComparingTo("3982.50");
        assertThat(result.qualityDeductionEurPerTon()).isEqualByComparingTo("100.00");
        assertThat(result.effectiveSellPricePerTonEur()).isEqualByComparingTo("3882.50");
        assertThat(result.netRevenueEur()).isEqualByComparingTo("46590.00");
        assertThat(result.effectiveDistanceKm()).isNull();
        assertThat(result.transportCostEur()).isEqualByComparingTo("950.00");
        assertThat(result.tollCostEur()).isEqualByComparingTo("125.00");
        assertThat(result.totalLogisticsCostEur()).isEqualByComparingTo("1075.00");
        assertThat(result.targetMarginEur()).isEqualByComparingTo("3000.00");
        assertThat(result.maxPurchasePriceTotalEur()).isEqualByComparingTo("42515.00");
        assertThat(result.maxPurchasePricePerTonEur()).isEqualByComparingTo("3542.92");
        assertThat(result.expectedNetProfitEur()).isEqualByComparingTo("3000.00");
        assertThat(result.crossBorder()).isTrue();
    }

    @Test
    void calculatesDomesticFixedPriceOneWayAndActualNetMarginForPlannedPurchasePrice() {
        MarginCalculationRequest request = MarginCalculationRequest.builder()
                .originCountry(CountryCode.DE)
                .destinationCountry(CountryCode.DE)
                .weightTons(new BigDecimal("5.000"))
                .priceInput(PriceInput.fixedBuyerPrice(new BigDecimal("5450.00")))
                .transportMode(TransportMode.OWN_TRUCK)
                .distanceKm(new BigDecimal("120.00"))
                .roundTrip(false)
                .truckCostPerKmEur(new BigDecimal("1.85"))
                .tollCostEur(new BigDecimal("65.00"))
                .targetMarginMode(MarginMode.EUR_TOTAL)
                .targetMarginValue(new BigDecimal("2000.00"))
                .plannedPurchasePricePerTonEur(new BigDecimal("4900.00"))
                .build();

        MarginCalculationResult result = service.calculate(request);

        assertThat(result.sellPriceSource()).isEqualTo(SellPriceSource.BUYER_FIXED_PRICE);
        assertThat(result.baseSellPricePerTonEur()).isEqualByComparingTo("5450.00");
        assertThat(result.qualityDeductionEurPerTon()).isEqualByComparingTo("0.00");
        assertThat(result.effectiveSellPricePerTonEur()).isEqualByComparingTo("5450.00");
        assertThat(result.netRevenueEur()).isEqualByComparingTo("27250.00");
        assertThat(result.effectiveDistanceKm()).isEqualByComparingTo("120.00");
        assertThat(result.transportCostEur()).isEqualByComparingTo("222.00");
        assertThat(result.totalLogisticsCostEur()).isEqualByComparingTo("287.00");
        assertThat(result.maxPurchasePriceTotalEur()).isEqualByComparingTo("24963.00");
        assertThat(result.maxPurchasePricePerTonEur()).isEqualByComparingTo("4992.60");
        assertThat(result.plannedPurchaseTotalEur()).isEqualByComparingTo("24500.00");
        assertThat(result.actualNetProfitEur()).isEqualByComparingTo("2463.00");
        assertThat(result.actualNetMarginPercent()).isEqualByComparingTo("9.04");
        assertThat(result.meetsTargetMargin()).isTrue();
        assertThat(result.expectedNetProfitEur()).isEqualByComparingTo("2463.00");
        assertThat(result.crossBorder()).isFalse();
        assertThat(result.complianceNotice()).isNull();
    }

    @Test
    void detectsBelowTargetAndNegativeActualMarginWhenPlannedPriceExceedsMaximum() {
        MarginCalculationRequest belowTarget = MarginCalculationRequest.builder()
                .originCountry(CountryCode.DE)
                .destinationCountry(CountryCode.DE)
                .weightTons(new BigDecimal("5.000"))
                .priceInput(PriceInput.fixedBuyerPrice(new BigDecimal("5450.00")))
                .transportMode(TransportMode.OWN_TRUCK)
                .distanceKm(new BigDecimal("120.00"))
                .roundTrip(false)
                .truckCostPerKmEur(new BigDecimal("1.85"))
                .tollCostEur(new BigDecimal("65.00"))
                .targetMarginMode(MarginMode.EUR_TOTAL)
                .targetMarginValue(new BigDecimal("2000.00"))
                .plannedPurchasePricePerTonEur(new BigDecimal("5200.00"))
                .build();

        MarginCalculationResult belowTargetResult = service.calculate(belowTarget);
        assertThat(belowTargetResult.actualNetProfitEur()).isEqualByComparingTo("963.00");
        assertThat(belowTargetResult.actualNetMarginPercent()).isEqualByComparingTo("3.53");
        assertThat(belowTargetResult.meetsTargetMargin()).isFalse();
        assertThat(belowTargetResult.expectedNetProfitEur()).isEqualByComparingTo("963.00");

        MarginCalculationRequest lossDeal = MarginCalculationRequest.builder()
                .originCountry(CountryCode.DE)
                .destinationCountry(CountryCode.DE)
                .weightTons(new BigDecimal("5.000"))
                .priceInput(PriceInput.fixedBuyerPrice(new BigDecimal("5450.00")))
                .transportMode(TransportMode.OWN_TRUCK)
                .distanceKm(new BigDecimal("120.00"))
                .roundTrip(false)
                .truckCostPerKmEur(new BigDecimal("1.85"))
                .tollCostEur(new BigDecimal("65.00"))
                .targetMarginMode(MarginMode.EUR_TOTAL)
                .targetMarginValue(new BigDecimal("2000.00"))
                .plannedPurchasePricePerTonEur(new BigDecimal("5500.00"))
                .build();

        MarginCalculationResult lossResult = service.calculate(lossDeal);
        assertThat(lossResult.actualNetProfitEur()).isEqualByComparingTo("-537.00");
        assertThat(lossResult.actualNetMarginPercent()).isEqualByComparingTo("-1.97");
        assertThat(lossResult.meetsTargetMargin()).isFalse();
    }

    @Test
    void supportsPureExchangeReferenceAndBuyerSpecificFactorOverride() {
        MarginCalculationRequest exchangeRefRequest = MarginCalculationRequest.builder()
                .originCountry(CountryCode.AT)
                .destinationCountry(CountryCode.AT)
                .weightTons(new BigDecimal("2.000"))
                .priceInput(PriceInput.exchangeReference(new BigDecimal("8850.00"), new BigDecimal("0.4500")))
                .transportMode(TransportMode.FREIGHT_FORWARDER)
                .freightForwarderFlatCostEur(new BigDecimal("200.00"))
                .tollCostEur(null)
                .targetMarginMode(MarginMode.EUR_TOTAL)
                .targetMarginValue(new BigDecimal("500.00"))
                .build();

        MarginCalculationResult refResult = service.calculate(exchangeRefRequest);
        assertThat(refResult.sellPriceSource()).isEqualTo(SellPriceSource.EXCHANGE_REFERENCE);
        assertThat(refResult.baseSellPricePerTonEur()).isEqualByComparingTo("3982.50");
        assertThat(refResult.tollCostEur()).isEqualByComparingTo("0.00");

        MarginCalculationRequest customBuyerFactorRequest = MarginCalculationRequest.builder()
                .originCountry(CountryCode.AT)
                .destinationCountry(CountryCode.AT)
                .weightTons(new BigDecimal("2.000"))
                .priceInput(PriceInput.exchangeFactorBuyerPrice(
                        new BigDecimal("8850.00"),
                        new BigDecimal("0.4800"),
                        new BigDecimal("0.4500")
                ))
                .transportMode(TransportMode.FREIGHT_FORWARDER)
                .freightForwarderFlatCostEur(new BigDecimal("200.00"))
                .targetMarginMode(MarginMode.EUR_TOTAL)
                .targetMarginValue(new BigDecimal("500.00"))
                .build();

        MarginCalculationResult customResult = service.calculate(customBuyerFactorRequest);
        assertThat(customResult.sellPriceSource()).isEqualTo(SellPriceSource.BUYER_EXCHANGE_FACTOR);
        assertThat(customResult.baseSellPricePerTonEur()).isEqualByComparingTo("4248.00");
    }

    @Test
    void marksUnprofitableSmallLoadAsNotEconomicallyViable() {
        MarginCalculationRequest request = MarginCalculationRequest.builder()
                .originCountry(CountryCode.OTHER)
                .destinationCountry(CountryCode.DE)
                .weightTons(new BigDecimal("0.100"))
                .priceInput(PriceInput.fixedBuyerPrice(new BigDecimal("2000.00")))
                .transportMode(TransportMode.FREIGHT_FORWARDER)
                .freightForwarderFlatCostEur(new BigDecimal("600.00"))
                .tollCostEur(new BigDecimal("100.00"))
                .targetMarginMode(MarginMode.EUR_TOTAL)
                .targetMarginValue(new BigDecimal("100.00"))
                .build();

        MarginCalculationResult result = service.calculate(request);

        assertThat(result.netRevenueEur()).isEqualByComparingTo("200.00");
        assertThat(result.maxPurchasePriceTotalEur()).isEqualByComparingTo("-600.00");
        assertThat(result.maxPurchasePricePerTonEur()).isEqualByComparingTo("-6000.00");
        assertThat(result.economicallyViable()).isFalse();
        assertThat(result.crossBorder()).isTrue();
        assertThat(result.complianceNotice()).isNotBlank();
    }

    @Test
    void clampsEffectiveSellPriceToZeroWhenEurPerTonDeductionExceedsBasePrice() {
        MarginCalculationRequest request = MarginCalculationRequest.builder()
                .originCountry(CountryCode.DE)
                .destinationCountry(CountryCode.DE)
                .weightTons(new BigDecimal("1.000"))
                .priceInput(PriceInput.fixedBuyerPrice(new BigDecimal("1000.00")))
                .qualityDeductionType(DeductionType.EUR_PER_TON)
                .qualityDeductionValue(new BigDecimal("1500.00"))
                .transportMode(TransportMode.FREIGHT_FORWARDER)
                .freightForwarderFlatCostEur(new BigDecimal("100.00"))
                .targetMarginMode(MarginMode.EUR_TOTAL)
                .targetMarginValue(new BigDecimal("100.00"))
                .build();

        MarginCalculationResult result = service.calculate(request);

        assertThat(result.effectiveSellPricePerTonEur()).isEqualByComparingTo("0.00");
        assertThat(result.netRevenueEur()).isEqualByComparingTo("0.00");
        assertThat(result.economicallyViable()).isFalse();
    }

    @Test
    void rejectsInvalidInputsWithIllegalArgumentException() {
        MarginCalculationRequest zeroWeight = MarginCalculationRequest.builder()
                .originCountry(CountryCode.DE)
                .destinationCountry(CountryCode.DE)
                .weightTons(BigDecimal.ZERO)
                .priceInput(PriceInput.fixedBuyerPrice(new BigDecimal("5000.00")))
                .transportMode(TransportMode.FREIGHT_FORWARDER)
                .freightForwarderFlatCostEur(BigDecimal.ZERO)
                .targetMarginMode(MarginMode.EUR_TOTAL)
                .targetMarginValue(BigDecimal.ZERO)
                .build();
        assertThatThrownBy(() -> service.calculate(zeroWeight))
                .isInstanceOf(IllegalArgumentException.class);

        MarginCalculationRequest missingExchangeRate = MarginCalculationRequest.builder()
                .originCountry(CountryCode.DE)
                .destinationCountry(CountryCode.DE)
                .weightTons(BigDecimal.ONE)
                .priceInput(PriceInput.exchangeOffsetBuyerPrice(null, new BigDecimal("-200.00")))
                .transportMode(TransportMode.FREIGHT_FORWARDER)
                .freightForwarderFlatCostEur(BigDecimal.ZERO)
                .targetMarginMode(MarginMode.EUR_TOTAL)
                .targetMarginValue(BigDecimal.ZERO)
                .build();
        assertThatThrownBy(() -> service.calculate(missingExchangeRate))
                .isInstanceOf(IllegalArgumentException.class);

        MarginCalculationRequest invalidPercentMargin = MarginCalculationRequest.builder()
                .originCountry(CountryCode.DE)
                .destinationCountry(CountryCode.DE)
                .weightTons(BigDecimal.ONE)
                .priceInput(PriceInput.fixedBuyerPrice(new BigDecimal("5000.00")))
                .transportMode(TransportMode.FREIGHT_FORWARDER)
                .freightForwarderFlatCostEur(BigDecimal.ZERO)
                .targetMarginMode(MarginMode.PERCENT_OF_REVENUE)
                .targetMarginValue(new BigDecimal("100.00"))
                .build();
        assertThatThrownBy(() -> service.calculate(invalidPercentMargin))
                .isInstanceOf(IllegalArgumentException.class);

        MarginCalculationRequest invalidPercentDeduction = MarginCalculationRequest.builder()
                .originCountry(CountryCode.DE)
                .destinationCountry(CountryCode.DE)
                .weightTons(BigDecimal.ONE)
                .priceInput(PriceInput.fixedBuyerPrice(new BigDecimal("5000.00")))
                .qualityDeductionType(DeductionType.PERCENT)
                .qualityDeductionValue(new BigDecimal("105.00"))
                .transportMode(TransportMode.FREIGHT_FORWARDER)
                .freightForwarderFlatCostEur(BigDecimal.ZERO)
                .targetMarginMode(MarginMode.EUR_TOTAL)
                .targetMarginValue(BigDecimal.ZERO)
                .build();
        assertThatThrownBy(() -> service.calculate(invalidPercentDeduction))
                .isInstanceOf(IllegalArgumentException.class);

        MarginCalculationRequest negativePlannedPrice = MarginCalculationRequest.builder()
                .originCountry(CountryCode.DE)
                .destinationCountry(CountryCode.DE)
                .weightTons(BigDecimal.ONE)
                .priceInput(PriceInput.fixedBuyerPrice(new BigDecimal("5000.00")))
                .transportMode(TransportMode.FREIGHT_FORWARDER)
                .freightForwarderFlatCostEur(BigDecimal.ZERO)
                .targetMarginMode(MarginMode.EUR_TOTAL)
                .targetMarginValue(BigDecimal.ZERO)
                .plannedPurchasePricePerTonEur(new BigDecimal("-50.00"))
                .build();
        assertThatThrownBy(() -> service.calculate(negativePlannedPrice))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
