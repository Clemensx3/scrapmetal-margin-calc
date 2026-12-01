package com.scrapmetal.margincalc.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "buyer_prices")
public class BuyerPrice {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "buyer_id", nullable = false)
    private Buyer buyer;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "metal_type_id", nullable = false)
    private MetalType metalType;

    @Enumerated(EnumType.STRING)
    @Column(name = "pricing_mode", nullable = false, length = 30)
    private PricingMode pricingMode;

    @Column(name = "fixed_price_per_ton_eur", precision = 12, scale = 2)
    private BigDecimal fixedPricePerTonEur;

    @Column(name = "exchange_offset_eur_per_ton", precision = 12, scale = 2)
    private BigDecimal exchangeOffsetEurPerTon;

    @Column(name = "exchange_factor", precision = 6, scale = 4)
    private BigDecimal exchangeFactor;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected BuyerPrice() {
    }

    private BuyerPrice(
            Buyer buyer,
            MetalType metalType,
            PricingMode pricingMode,
            BigDecimal fixedPricePerTonEur,
            BigDecimal exchangeOffsetEurPerTon,
            BigDecimal exchangeFactor
    ) {
        this.buyer = buyer;
        this.metalType = metalType;
        this.pricingMode = pricingMode;
        this.fixedPricePerTonEur = fixedPricePerTonEur;
        this.exchangeOffsetEurPerTon = exchangeOffsetEurPerTon;
        this.exchangeFactor = exchangeFactor;
    }

    public static BuyerPrice fixedPrice(Buyer buyer, MetalType metalType, BigDecimal fixedPricePerTonEur) {
        return new BuyerPrice(buyer, metalType, PricingMode.FIXED_PRICE, fixedPricePerTonEur, null, null);
    }

    public static BuyerPrice exchangeOffset(Buyer buyer, MetalType metalType, BigDecimal offsetEurPerTon) {
        return new BuyerPrice(buyer, metalType, PricingMode.EXCHANGE_OFFSET, null, offsetEurPerTon, null);
    }

    public static BuyerPrice exchangeFactor(Buyer buyer, MetalType metalType, BigDecimal exchangeFactor) {
        return new BuyerPrice(buyer, metalType, PricingMode.EXCHANGE_FACTOR, null, null, exchangeFactor);
    }

    @PrePersist
    @PreUpdate
    void touchUpdatedAt() {
        this.updatedAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public Buyer getBuyer() {
        return buyer;
    }

    public MetalType getMetalType() {
        return metalType;
    }

    public PricingMode getPricingMode() {
        return pricingMode;
    }

    public void setPricingMode(PricingMode pricingMode) {
        this.pricingMode = pricingMode;
    }

    public BigDecimal getFixedPricePerTonEur() {
        return fixedPricePerTonEur;
    }

    public void setFixedPricePerTonEur(BigDecimal fixedPricePerTonEur) {
        this.fixedPricePerTonEur = fixedPricePerTonEur;
    }

    public BigDecimal getExchangeOffsetEurPerTon() {
        return exchangeOffsetEurPerTon;
    }

    public void setExchangeOffsetEurPerTon(BigDecimal exchangeOffsetEurPerTon) {
        this.exchangeOffsetEurPerTon = exchangeOffsetEurPerTon;
    }

    public BigDecimal getExchangeFactor() {
        return exchangeFactor;
    }

    public void setExchangeFactor(BigDecimal exchangeFactor) {
        this.exchangeFactor = exchangeFactor;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
