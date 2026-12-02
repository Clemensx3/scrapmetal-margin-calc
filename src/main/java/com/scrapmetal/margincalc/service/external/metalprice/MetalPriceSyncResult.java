package com.scrapmetal.margincalc.service.external.metalprice;

import java.time.Instant;

public record MetalPriceSyncResult(
        MetalPriceSyncStatus status,
        int savedCount,
        Instant syncedAt,
        String message
) {
    public static MetalPriceSyncResult synced(int savedCount, Instant syncedAt) {
        return new MetalPriceSyncResult(
                MetalPriceSyncStatus.SYNCED,
                savedCount,
                syncedAt,
                savedCount + " Börsenkurse aktualisiert."
        );
    }

    public static MetalPriceSyncResult fallbackUsed(String message) {
        return new MetalPriceSyncResult(MetalPriceSyncStatus.FALLBACK_USED, 0, null, message);
    }

    public static MetalPriceSyncResult skipped(String message) {
        return new MetalPriceSyncResult(MetalPriceSyncStatus.SKIPPED, 0, null, message);
    }

    public static MetalPriceSyncResult rateLimited(String message) {
        return new MetalPriceSyncResult(MetalPriceSyncStatus.RATE_LIMITED, 0, null, message);
    }

    public static MetalPriceSyncResult failed(String message) {
        return new MetalPriceSyncResult(MetalPriceSyncStatus.FAILED, 0, null, message);
    }
}
