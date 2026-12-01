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
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "deal_calculations")
public class DealCalculation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "origin_country", nullable = false, length = 10)
    private CountryCode originCountry;

    @Column(name = "pickup_location", nullable = false, length = 150)
    private String pickupLocation;

    @Enumerated(EnumType.STRING)
    @Column(name = "destination_country", nullable = false, length = 10)
    private CountryCode destinationCountry;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "buyer_id")
    private Buyer buyer;

    @Column(name = "buyer_name_snapshot", nullable = false, length = 150)
    private String buyerNameSnapshot;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "metal_type_id")
    private MetalType metalType;

    @Column(name = "metal_name_snapshot", nullable = false, length = 120)
    private String metalNameSnapshot;

    @Column(name = "weight_tons", nullable = false, precision = 10, scale = 3)
    private BigDecimal weightTons;

    @Enumerated(EnumType.STRING)
    @Column(name = "quality_deduction_type", length = 20)
    private DeductionType qualityDeductionType;

    @Column(name = "quality_deduction_value", precision = 12, scale = 2)
    private BigDecimal qualityDeductionValue;

    @Enumerated(EnumType.STRING)
    @Column(name = "transport_mode", nullable = false, length = 30)
    private TransportMode transportMode;

    @Column(name = "distance_km", precision = 10, scale = 2)
    private BigDecimal distanceKm;

    @Column(name = "round_trip", nullable = false)
    private boolean roundTrip = true;

    @Column(name = "transport_cost_eur", nullable = false, precision = 12, scale = 2)
    private BigDecimal transportCostEur;

    @Column(name = "toll_cost_eur", nullable = false, precision = 12, scale = 2)
    private BigDecimal tollCostEur;

    @Enumerated(EnumType.STRING)
    @Column(name = "target_margin_mode", nullable = false, length = 30)
    private MarginMode targetMarginMode;

    @Column(name = "target_margin_value", nullable = false, precision = 12, scale = 2)
    private BigDecimal targetMarginValue;

    @Column(name = "effective_sell_price_per_ton_eur", nullable = false, precision = 12, scale = 2)
    private BigDecimal effectiveSellPricePerTonEur;

    @Column(name = "net_revenue_eur", nullable = false, precision = 14, scale = 2)
    private BigDecimal netRevenueEur;

    @Column(name = "max_purchase_price_per_ton_eur", nullable = false, precision = 12, scale = 2)
    private BigDecimal maxPurchasePricePerTonEur;

    @Column(name = "max_purchase_price_total_eur", nullable = false, precision = 14, scale = 2)
    private BigDecimal maxPurchasePriceTotalEur;

    @Column(name = "offered_purchase_price_per_ton_eur", precision = 12, scale = 2)
    private BigDecimal offeredPurchasePricePerTonEur;

    @Column(name = "expected_net_profit_eur", nullable = false, precision = 14, scale = 2)
    private BigDecimal expectedNetProfitEur;

    @Column(name = "cross_border", nullable = false)
    private boolean crossBorder;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private DealStatus status = DealStatus.OPEN;

    @Column(name = "notes", length = 500)
    private String notes;

    protected DealCalculation() {
    }

    @PrePersist
    void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = Instant.now();
        }
        if (this.status == null) {
            this.status = DealStatus.OPEN;
        }
    }

    public static Builder builder() {
        return new Builder();
    }

    public Long getId() {
        return id;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public CountryCode getOriginCountry() {
        return originCountry;
    }

    public String getPickupLocation() {
        return pickupLocation;
    }

    public CountryCode getDestinationCountry() {
        return destinationCountry;
    }

    public Buyer getBuyer() {
        return buyer;
    }

    public String getBuyerNameSnapshot() {
        return buyerNameSnapshot;
    }

    public MetalType getMetalType() {
        return metalType;
    }

    public String getMetalNameSnapshot() {
        return metalNameSnapshot;
    }

    public BigDecimal getWeightTons() {
        return weightTons;
    }

    public DeductionType getQualityDeductionType() {
        return qualityDeductionType;
    }

    public BigDecimal getQualityDeductionValue() {
        return qualityDeductionValue;
    }

    public TransportMode getTransportMode() {
        return transportMode;
    }

    public BigDecimal getDistanceKm() {
        return distanceKm;
    }

    public boolean isRoundTrip() {
        return roundTrip;
    }

    public BigDecimal getTransportCostEur() {
        return transportCostEur;
    }

    public BigDecimal getTollCostEur() {
        return tollCostEur;
    }

    public MarginMode getTargetMarginMode() {
        return targetMarginMode;
    }

    public BigDecimal getTargetMarginValue() {
        return targetMarginValue;
    }

    public BigDecimal getEffectiveSellPricePerTonEur() {
        return effectiveSellPricePerTonEur;
    }

    public BigDecimal getNetRevenueEur() {
        return netRevenueEur;
    }

    public BigDecimal getMaxPurchasePricePerTonEur() {
        return maxPurchasePricePerTonEur;
    }

    public BigDecimal getMaxPurchasePriceTotalEur() {
        return maxPurchasePriceTotalEur;
    }

    public BigDecimal getOfferedPurchasePricePerTonEur() {
        return offeredPurchasePricePerTonEur;
    }

    public void setOfferedPurchasePricePerTonEur(BigDecimal offeredPurchasePricePerTonEur) {
        this.offeredPurchasePricePerTonEur = offeredPurchasePricePerTonEur;
    }

    public BigDecimal getExpectedNetProfitEur() {
        return expectedNetProfitEur;
    }

    public boolean isCrossBorder() {
        return crossBorder;
    }

    public DealStatus getStatus() {
        return status;
    }

    public void setStatus(DealStatus status) {
        this.status = status;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public static final class Builder {
        private final DealCalculation target = new DealCalculation();

        public Builder createdAt(Instant createdAt) {
            target.createdAt = createdAt;
            return this;
        }

        public Builder originCountry(CountryCode originCountry) {
            target.originCountry = originCountry;
            return this;
        }

        public Builder pickupLocation(String pickupLocation) {
            target.pickupLocation = pickupLocation;
            return this;
        }

        public Builder destinationCountry(CountryCode destinationCountry) {
            target.destinationCountry = destinationCountry;
            return this;
        }

        public Builder buyer(Buyer buyer) {
            target.buyer = buyer;
            return this;
        }

        public Builder buyerNameSnapshot(String buyerNameSnapshot) {
            target.buyerNameSnapshot = buyerNameSnapshot;
            return this;
        }

        public Builder metalType(MetalType metalType) {
            target.metalType = metalType;
            return this;
        }

        public Builder metalNameSnapshot(String metalNameSnapshot) {
            target.metalNameSnapshot = metalNameSnapshot;
            return this;
        }

        public Builder weightTons(BigDecimal weightTons) {
            target.weightTons = weightTons;
            return this;
        }

        public Builder qualityDeductionType(DeductionType qualityDeductionType) {
            target.qualityDeductionType = qualityDeductionType;
            return this;
        }

        public Builder qualityDeductionValue(BigDecimal qualityDeductionValue) {
            target.qualityDeductionValue = qualityDeductionValue;
            return this;
        }

        public Builder transportMode(TransportMode transportMode) {
            target.transportMode = transportMode;
            return this;
        }

        public Builder distanceKm(BigDecimal distanceKm) {
            target.distanceKm = distanceKm;
            return this;
        }

        public Builder roundTrip(boolean roundTrip) {
            target.roundTrip = roundTrip;
            return this;
        }

        public Builder transportCostEur(BigDecimal transportCostEur) {
            target.transportCostEur = transportCostEur;
            return this;
        }

        public Builder tollCostEur(BigDecimal tollCostEur) {
            target.tollCostEur = tollCostEur;
            return this;
        }

        public Builder targetMarginMode(MarginMode targetMarginMode) {
            target.targetMarginMode = targetMarginMode;
            return this;
        }

        public Builder targetMarginValue(BigDecimal targetMarginValue) {
            target.targetMarginValue = targetMarginValue;
            return this;
        }

        public Builder effectiveSellPricePerTonEur(BigDecimal effectiveSellPricePerTonEur) {
            target.effectiveSellPricePerTonEur = effectiveSellPricePerTonEur;
            return this;
        }

        public Builder netRevenueEur(BigDecimal netRevenueEur) {
            target.netRevenueEur = netRevenueEur;
            return this;
        }

        public Builder maxPurchasePricePerTonEur(BigDecimal maxPurchasePricePerTonEur) {
            target.maxPurchasePricePerTonEur = maxPurchasePricePerTonEur;
            return this;
        }

        public Builder maxPurchasePriceTotalEur(BigDecimal maxPurchasePriceTotalEur) {
            target.maxPurchasePriceTotalEur = maxPurchasePriceTotalEur;
            return this;
        }

        public Builder offeredPurchasePricePerTonEur(BigDecimal offeredPurchasePricePerTonEur) {
            target.offeredPurchasePricePerTonEur = offeredPurchasePricePerTonEur;
            return this;
        }

        public Builder expectedNetProfitEur(BigDecimal expectedNetProfitEur) {
            target.expectedNetProfitEur = expectedNetProfitEur;
            return this;
        }

        public Builder crossBorder(boolean crossBorder) {
            target.crossBorder = crossBorder;
            return this;
        }

        public Builder status(DealStatus status) {
            target.status = status;
            return this;
        }

        public Builder notes(String notes) {
            target.notes = notes;
            return this;
        }

        public DealCalculation build() {
            return target;
        }
    }
}
