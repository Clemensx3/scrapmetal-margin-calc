package com.scrapmetal.margincalc.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "global_settings")
public class GlobalSettings {

    public static final Long SINGLETON_ID = 1L;

    @Id
    @Column(name = "id", nullable = false)
    private Long id = SINGLETON_ID;

    @Column(name = "truck_cost_per_km_eur", nullable = false, precision = 10, scale = 2)
    private BigDecimal truckCostPerKmEur;

    @Column(name = "default_round_trip", nullable = false)
    private boolean defaultRoundTrip = true;

    @Enumerated(EnumType.STRING)
    @Column(name = "default_min_margin_mode", nullable = false, length = 30)
    private MarginMode defaultMinMarginMode;

    @Column(name = "default_min_margin_value", nullable = false, precision = 12, scale = 2)
    private BigDecimal defaultMinMarginValue;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected GlobalSettings() {
    }

    public GlobalSettings(
            BigDecimal truckCostPerKmEur,
            boolean defaultRoundTrip,
            MarginMode defaultMinMarginMode,
            BigDecimal defaultMinMarginValue
    ) {
        this.id = SINGLETON_ID;
        this.truckCostPerKmEur = truckCostPerKmEur;
        this.defaultRoundTrip = defaultRoundTrip;
        this.defaultMinMarginMode = defaultMinMarginMode;
        this.defaultMinMarginValue = defaultMinMarginValue;
    }

    @PrePersist
    @PreUpdate
    void touchUpdatedAt() {
        this.id = SINGLETON_ID;
        this.updatedAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public BigDecimal getTruckCostPerKmEur() {
        return truckCostPerKmEur;
    }

    public void setTruckCostPerKmEur(BigDecimal truckCostPerKmEur) {
        this.truckCostPerKmEur = truckCostPerKmEur;
    }

    public boolean isDefaultRoundTrip() {
        return defaultRoundTrip;
    }

    public void setDefaultRoundTrip(boolean defaultRoundTrip) {
        this.defaultRoundTrip = defaultRoundTrip;
    }

    public MarginMode getDefaultMinMarginMode() {
        return defaultMinMarginMode;
    }

    public void setDefaultMinMarginMode(MarginMode defaultMinMarginMode) {
        this.defaultMinMarginMode = defaultMinMarginMode;
    }

    public BigDecimal getDefaultMinMarginValue() {
        return defaultMinMarginValue;
    }

    public void setDefaultMinMarginValue(BigDecimal defaultMinMarginValue) {
        this.defaultMinMarginValue = defaultMinMarginValue;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
