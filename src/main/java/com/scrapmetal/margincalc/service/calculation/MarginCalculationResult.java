package com.scrapmetal.margincalc.service.calculation;

import java.math.BigDecimal;

public record MarginCalculationResult(
        SellPriceSource sellPriceSource,
        BigDecimal baseSellPricePerTonEur,
        BigDecimal qualityDeductionEurPerTon,
        BigDecimal effectiveSellPricePerTonEur,
        BigDecimal netRevenueEur,
        BigDecimal effectiveDistanceKm,
        BigDecimal transportCostEur,
        BigDecimal tollCostEur,
        BigDecimal totalLogisticsCostEur,
        BigDecimal targetMarginEur,
        BigDecimal maxPurchasePriceTotalEur,
        BigDecimal maxPurchasePricePerTonEur,
        BigDecimal plannedPurchaseTotalEur,
        BigDecimal actualNetProfitEur,
        BigDecimal actualNetMarginPercent,
        Boolean meetsTargetMargin,
        BigDecimal expectedNetProfitEur,
        boolean economicallyViable,
        boolean crossBorder,
        String complianceNotice
) {
}
