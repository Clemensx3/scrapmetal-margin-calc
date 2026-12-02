package com.scrapmetal.margincalc.service.external.metalprice;

import java.math.BigDecimal;

public enum MetalPriceUnit {
    /**
     * Standard avoirdupois ounce (MetalpriceAPI default for industrial metals such as XCU, ALU).
     * 1 metric ton = 1000 kg = 35,273.96195 oz.
     */
    OUNCE(new BigDecimal("35273.96195")),

    /**
     * Troy ounce (31.1034768 g).
     * 1 metric ton = 32,150.7465686 troy oz.
     */
    TROY_OUNCE(new BigDecimal("32150.7465686")),

    /**
     * Kilogram (available on paid MetalpriceAPI plans with unit=kilogram).
     */
    KILOGRAM(new BigDecimal("1000")),

    /**
     * Direct EUR per metric ton.
     */
    METRIC_TON(BigDecimal.ONE);

    private final BigDecimal unitsPerMetricTon;

    MetalPriceUnit(BigDecimal unitsPerMetricTon) {
        this.unitsPerMetricTon = unitsPerMetricTon;
    }

    public BigDecimal unitsPerMetricTon() {
        return unitsPerMetricTon;
    }
}
