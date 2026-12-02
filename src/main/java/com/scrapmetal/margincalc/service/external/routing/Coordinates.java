package com.scrapmetal.margincalc.service.external.routing;

import java.math.BigDecimal;

public record Coordinates(
        BigDecimal latitude,
        BigDecimal longitude
) {
}
