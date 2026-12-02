package com.scrapmetal.margincalc.service.external.routing;

import java.math.BigDecimal;

public record RouteDistanceResult(
        boolean available,
        boolean fromCache,
        BigDecimal distanceKm,
        Integer durationMinutes,
        String message
) {
    public static RouteDistanceResult fromApi(BigDecimal distanceKm, Integer durationMinutes) {
        return new RouteDistanceResult(true, false, distanceKm, durationMinutes, null);
    }

    public static RouteDistanceResult fromCache(BigDecimal distanceKm, Integer durationMinutes) {
        return new RouteDistanceResult(true, true, distanceKm, durationMinutes, null);
    }

    public static RouteDistanceResult unavailable(String message) {
        return new RouteDistanceResult(false, false, null, null, message);
    }
}
