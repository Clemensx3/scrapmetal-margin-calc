package com.scrapmetal.margincalc.service.calculation;

import com.scrapmetal.margincalc.domain.CountryCode;
import com.scrapmetal.margincalc.domain.DeductionType;
import com.scrapmetal.margincalc.domain.MarginMode;
import com.scrapmetal.margincalc.domain.TransportMode;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Service
public class MarginCalculationService {

    public static final String CROSS_BORDER_COMPLIANCE_NOTICE =
            "EU-B2B Reverse Charge & Transportdokumente CMR / Anhang VII beachten";

    private static final BigDecimal HUNDRED = new BigDecimal("100");
    private static final BigDecimal TWO = new BigDecimal("2");
    private static final BigDecimal ZERO_MONEY = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

    public MarginCalculationResult calculate(MarginCalculationRequest request) {
        validateRequest(request);

        ResolvedBasePrice resolvedBasePrice = resolveBaseSellPrice(request.priceInput());
        BigDecimal baseSellPrice = scaleMoney(resolvedBasePrice.basePricePerTonEur());

        BigDecimal qualityDeductionEurPerTon = calculateQualityDeduction(
                baseSellPrice,
                request.qualityDeductionType(),
                request.qualityDeductionValue()
        );
        BigDecimal effectiveSellPricePerTon = scaleMoney(
                baseSellPrice.subtract(qualityDeductionEurPerTon).max(BigDecimal.ZERO)
        );
        BigDecimal netRevenueEur = scaleMoney(effectiveSellPricePerTon.multiply(request.weightTons()));

        ResolvedLogistics logistics = calculateLogistics(request);
        BigDecimal tollCostEur = request.tollCostEur() == null ? ZERO_MONEY : scaleMoney(request.tollCostEur());
        BigDecimal totalLogisticsCostEur = scaleMoney(logistics.transportCostEur().add(tollCostEur));

        BigDecimal targetMarginEur = calculateTargetMargin(
                netRevenueEur,
                request.targetMarginMode(),
                request.targetMarginValue()
        );

        BigDecimal maxPurchasePriceTotalEur = scaleMoney(
                netRevenueEur.subtract(totalLogisticsCostEur).subtract(targetMarginEur)
        );
        BigDecimal maxPurchasePricePerTonEur = maxPurchasePriceTotalEur.divide(
                request.weightTons(), 2, RoundingMode.HALF_UP
        );

        BigDecimal plannedPurchaseTotalEur = null;
        BigDecimal actualNetProfitEur = null;
        BigDecimal actualNetMarginPercent = null;
        Boolean meetsTargetMargin = null;
        BigDecimal expectedNetProfitEur = targetMarginEur;

        if (request.plannedPurchasePricePerTonEur() != null) {
            plannedPurchaseTotalEur = scaleMoney(
                    request.plannedPurchasePricePerTonEur().multiply(request.weightTons())
            );
            actualNetProfitEur = scaleMoney(
                    netRevenueEur.subtract(totalLogisticsCostEur).subtract(plannedPurchaseTotalEur)
            );
            actualNetMarginPercent = netRevenueEur.compareTo(BigDecimal.ZERO) > 0
                    ? actualNetProfitEur.multiply(HUNDRED).divide(netRevenueEur, 2, RoundingMode.HALF_UP)
                    : ZERO_MONEY;
            meetsTargetMargin = actualNetProfitEur.compareTo(targetMarginEur) >= 0;
            expectedNetProfitEur = actualNetProfitEur;
        }

        boolean economicallyViable = maxPurchasePriceTotalEur.compareTo(BigDecimal.ZERO) > 0;
        boolean crossBorder = isCrossBorder(request.originCountry(), request.destinationCountry());
        String complianceNotice = crossBorder ? CROSS_BORDER_COMPLIANCE_NOTICE : null;

        return new MarginCalculationResult(
                resolvedBasePrice.source(),
                baseSellPrice,
                qualityDeductionEurPerTon,
                effectiveSellPricePerTon,
                netRevenueEur,
                logistics.effectiveDistanceKm(),
                logistics.transportCostEur(),
                tollCostEur,
                totalLogisticsCostEur,
                targetMarginEur,
                maxPurchasePriceTotalEur,
                maxPurchasePricePerTonEur,
                plannedPurchaseTotalEur,
                actualNetProfitEur,
                actualNetMarginPercent,
                meetsTargetMargin,
                expectedNetProfitEur,
                economicallyViable,
                crossBorder,
                complianceNotice
        );
    }

    private void validateRequest(MarginCalculationRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Calculation request must not be null.");
        }
        if (request.originCountry() == null || request.destinationCountry() == null) {
            throw new IllegalArgumentException("Origin and destination countries must be specified.");
        }
        if (request.weightTons() == null || request.weightTons().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Weight in tons must be positive.");
        }
        if (request.priceInput() == null) {
            throw new IllegalArgumentException("Price input must not be null.");
        }
        if (request.transportMode() == null) {
            throw new IllegalArgumentException("Transport mode must not be null.");
        }
        if (request.tollCostEur() != null && request.tollCostEur().compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Toll cost must not be negative.");
        }
        if (request.targetMarginMode() == null) {
            throw new IllegalArgumentException("Target margin mode must not be null.");
        }
        if (request.plannedPurchasePricePerTonEur() != null
                && request.plannedPurchasePricePerTonEur().compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Planned purchase price per ton must not be negative.");
        }
    }

    private ResolvedBasePrice resolveBaseSellPrice(PriceInput input) {
        if (input.buyerPricingMode() == null) {
            BigDecimal exchangeRate = requirePositive(input.exchangePricePerTonEur(), "Exchange price per ton");
            BigDecimal factor = input.metalDefaultExchangeFactor() != null
                    ? requirePositive(input.metalDefaultExchangeFactor(), "Metal default exchange factor")
                    : BigDecimal.ONE;
            return new ResolvedBasePrice(SellPriceSource.EXCHANGE_REFERENCE, exchangeRate.multiply(factor));
        }

        return switch (input.buyerPricingMode()) {
            case FIXED_PRICE -> new ResolvedBasePrice(
                    SellPriceSource.BUYER_FIXED_PRICE,
                    requirePositive(input.buyerFixedPricePerTonEur(), "Buyer fixed price per ton")
            );
            case EXCHANGE_OFFSET -> {
                BigDecimal exchangeRate = requirePositive(input.exchangePricePerTonEur(), "Exchange price per ton");
                BigDecimal offset = input.buyerExchangeOffsetEurPerTon() != null
                        ? input.buyerExchangeOffsetEurPerTon()
                        : BigDecimal.ZERO;
                BigDecimal computed = exchangeRate.add(offset);
                requirePositive(computed, "Resolved buyer exchange offset price");
                yield new ResolvedBasePrice(SellPriceSource.BUYER_EXCHANGE_OFFSET, computed);
            }
            case EXCHANGE_FACTOR -> {
                BigDecimal exchangeRate = requirePositive(input.exchangePricePerTonEur(), "Exchange price per ton");
                BigDecimal chosenFactor = input.buyerExchangeFactor() != null
                        ? input.buyerExchangeFactor()
                        : input.metalDefaultExchangeFactor();
                BigDecimal factor = requirePositive(chosenFactor, "Exchange factor");
                yield new ResolvedBasePrice(SellPriceSource.BUYER_EXCHANGE_FACTOR, exchangeRate.multiply(factor));
            }
        };
    }

    private BigDecimal calculateQualityDeduction(
            BigDecimal baseSellPrice,
            DeductionType deductionType,
            BigDecimal deductionValue
    ) {
        if (deductionType == null || deductionValue == null || deductionValue.compareTo(BigDecimal.ZERO) == 0) {
            return ZERO_MONEY;
        }
        if (deductionValue.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Quality deduction must not be negative.");
        }
        return switch (deductionType) {
            case PERCENT -> {
                if (deductionValue.compareTo(HUNDRED) > 0) {
                    throw new IllegalArgumentException("Percentage quality deduction must not exceed 100%.");
                }
                yield scaleMoney(baseSellPrice.multiply(deductionValue).divide(HUNDRED, 6, RoundingMode.HALF_UP));
            }
            case EUR_PER_TON -> scaleMoney(deductionValue);
        };
    }

    private ResolvedLogistics calculateLogistics(MarginCalculationRequest request) {
        return switch (request.transportMode()) {
            case OWN_TRUCK -> {
                BigDecimal distance = requireNonNegative(request.distanceKm(), "Distance (km)");
                BigDecimal costPerKm = requireNonNegative(request.truckCostPerKmEur(), "Truck cost per km");
                BigDecimal effectiveDistance = scaleMoney(request.roundTrip() ? distance.multiply(TWO) : distance);
                BigDecimal transportCost = scaleMoney(effectiveDistance.multiply(costPerKm));
                yield new ResolvedLogistics(effectiveDistance, transportCost);
            }
            case FREIGHT_FORWARDER -> {
                BigDecimal flatCost = requireNonNegative(
                        request.freightForwarderFlatCostEur(),
                        "Freight forwarder flat cost"
                );
                BigDecimal infoDistance = request.distanceKm() != null ? scaleMoney(request.distanceKm()) : null;
                yield new ResolvedLogistics(infoDistance, scaleMoney(flatCost));
            }
        };
    }

    private BigDecimal calculateTargetMargin(BigDecimal netRevenueEur, MarginMode mode, BigDecimal value) {
        BigDecimal marginValue = value == null ? BigDecimal.ZERO : value;
        if (marginValue.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Target margin must not be negative.");
        }
        return switch (mode) {
            case EUR_TOTAL -> scaleMoney(marginValue);
            case PERCENT_OF_REVENUE -> {
                if (marginValue.compareTo(HUNDRED) >= 0) {
                    throw new IllegalArgumentException("Percentage target margin must be below 100%.");
                }
                yield scaleMoney(netRevenueEur.multiply(marginValue).divide(HUNDRED, 6, RoundingMode.HALF_UP));
            }
        };
    }

    private boolean isCrossBorder(CountryCode origin, CountryCode destination) {
        return origin != destination || origin == CountryCode.OTHER || destination == CountryCode.OTHER;
    }

    private BigDecimal requirePositive(BigDecimal value, String fieldName) {
        if (value == null || value.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException(fieldName + " must be positive.");
        }
        return value;
    }

    private BigDecimal requireNonNegative(BigDecimal value, String fieldName) {
        if (value == null || value.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException(fieldName + " must not be null or negative.");
        }
        return value;
    }

    private BigDecimal scaleMoney(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP);
    }

    private record ResolvedBasePrice(SellPriceSource source, BigDecimal basePricePerTonEur) {
    }

    private record ResolvedLogistics(BigDecimal effectiveDistanceKm, BigDecimal transportCostEur) {
    }
}
