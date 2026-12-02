package com.scrapmetal.margincalc.service.external.routing;

import java.math.BigDecimal;

public record RouteSummary(
        BigDecimal distanceKm,
        int durationMinutes
) {
}
