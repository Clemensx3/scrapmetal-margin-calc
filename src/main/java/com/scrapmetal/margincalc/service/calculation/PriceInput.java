package com.scrapmetal.margincalc.service.calculation;

import com.scrapmetal.margincalc.domain.PricingMode;

import java.math.BigDecimal;

public record PriceInput(
        PricingMode buyerPricingMode,
        BigDecimal buyerFixedPricePerTonEur,
        BigDecimal buyerExchangeOffsetEurPerTon,
        BigDecimal buyerExchangeFactor,
        BigDecimal exchangePricePerTonEur,
        BigDecimal metalDefaultExchangeFactor
) {
    public static PriceInput fixedBuyerPrice(BigDecimal fixedPricePerTonEur) {
        return new PriceInput(PricingMode.FIXED_PRICE, fixedPricePerTonEur, null, null, null, null);
    }

    public static PriceInput exchangeOffsetBuyerPrice(BigDecimal exchangePricePerTonEur, BigDecimal offsetEurPerTon) {
        return new PriceInput(PricingMode.EXCHANGE_OFFSET, null, offsetEurPerTon, null, exchangePricePerTonEur, null);
    }

    public static PriceInput exchangeFactorBuyerPrice(
            BigDecimal exchangePricePerTonEur,
            BigDecimal buyerExchangeFactor,
            BigDecimal metalDefaultExchangeFactor
    ) {
        return new PriceInput(
                PricingMode.EXCHANGE_FACTOR,
                null,
                null,
                buyerExchangeFactor,
                exchangePricePerTonEur,
                metalDefaultExchangeFactor
        );
    }

    public static PriceInput exchangeReference(BigDecimal exchangePricePerTonEur, BigDecimal metalDefaultExchangeFactor) {
        return new PriceInput(null, null, null, null, exchangePricePerTonEur, metalDefaultExchangeFactor);
    }
}
