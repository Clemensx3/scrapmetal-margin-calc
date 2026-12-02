package com.scrapmetal.margincalc.service.external.metalprice;

public enum MetalPriceSyncStatus {
    SYNCED,
    FALLBACK_USED,
    SKIPPED,
    RATE_LIMITED,
    FAILED
}
