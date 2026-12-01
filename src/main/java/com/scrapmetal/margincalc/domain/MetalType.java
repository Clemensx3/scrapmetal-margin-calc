package com.scrapmetal.margincalc.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "metal_types")
public class MetalType {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "code", nullable = false, unique = true, length = 50)
    private String code;

    @Column(name = "name", nullable = false, unique = true, length = 120)
    private String name;

    @Column(name = "exchange_symbol", length = 20)
    private String exchangeSymbol;

    @Column(name = "default_exchange_factor", nullable = false, precision = 6, scale = 4)
    private BigDecimal defaultExchangeFactor = BigDecimal.ONE;

    @Column(name = "active", nullable = false)
    private boolean active = true;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected MetalType() {
    }

    public MetalType(String code, String name, String exchangeSymbol, BigDecimal defaultExchangeFactor, boolean active) {
        this.code = code;
        this.name = name;
        this.exchangeSymbol = exchangeSymbol;
        this.defaultExchangeFactor = defaultExchangeFactor != null ? defaultExchangeFactor : BigDecimal.ONE;
        this.active = active;
    }

    @PrePersist
    void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = Instant.now();
        }
    }

    public Long getId() {
        return id;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getExchangeSymbol() {
        return exchangeSymbol;
    }

    public void setExchangeSymbol(String exchangeSymbol) {
        this.exchangeSymbol = exchangeSymbol;
    }

    public BigDecimal getDefaultExchangeFactor() {
        return defaultExchangeFactor;
    }

    public void setDefaultExchangeFactor(BigDecimal defaultExchangeFactor) {
        this.defaultExchangeFactor = defaultExchangeFactor;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
