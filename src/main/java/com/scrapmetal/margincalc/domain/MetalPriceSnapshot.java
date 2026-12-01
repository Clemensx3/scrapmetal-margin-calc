package com.scrapmetal.margincalc.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "metal_price_snapshots")
public class MetalPriceSnapshot {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "symbol", nullable = false, length = 20)
    private String symbol;

    @Column(name = "price_per_ton_eur", nullable = false, precision = 12, scale = 2)
    private BigDecimal pricePerTonEur;

    @Column(name = "source", nullable = false, length = 50)
    private String source;

    @Column(name = "fetched_at", nullable = false)
    private Instant fetchedAt;

    protected MetalPriceSnapshot() {
    }

    public MetalPriceSnapshot(String symbol, BigDecimal pricePerTonEur, String source, Instant fetchedAt) {
        this.symbol = symbol;
        this.pricePerTonEur = pricePerTonEur;
        this.source = source;
        this.fetchedAt = fetchedAt != null ? fetchedAt : Instant.now();
    }

    public Long getId() {
        return id;
    }

    public String getSymbol() {
        return symbol;
    }

    public BigDecimal getPricePerTonEur() {
        return pricePerTonEur;
    }

    public String getSource() {
        return source;
    }

    public Instant getFetchedAt() {
        return fetchedAt;
    }
}
