package com.scrapmetal.margincalc.service.calculation;

import com.scrapmetal.margincalc.domain.CountryCode;
import com.scrapmetal.margincalc.domain.DeductionType;
import com.scrapmetal.margincalc.domain.MarginMode;
import com.scrapmetal.margincalc.domain.TransportMode;

import java.math.BigDecimal;

public record MarginCalculationRequest(
        CountryCode originCountry,
        CountryCode destinationCountry,
        BigDecimal weightTons,
        PriceInput priceInput,
        DeductionType qualityDeductionType,
        BigDecimal qualityDeductionValue,
        TransportMode transportMode,
        BigDecimal distanceKm,
        boolean roundTrip,
        BigDecimal truckCostPerKmEur,
        BigDecimal freightForwarderFlatCostEur,
        BigDecimal tollCostEur,
        MarginMode targetMarginMode,
        BigDecimal targetMarginValue,
        BigDecimal plannedPurchasePricePerTonEur
) {
    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {
        private CountryCode originCountry;
        private CountryCode destinationCountry;
        private BigDecimal weightTons;
        private PriceInput priceInput;
        private DeductionType qualityDeductionType;
        private BigDecimal qualityDeductionValue;
        private TransportMode transportMode;
        private BigDecimal distanceKm;
        private boolean roundTrip = true;
        private BigDecimal truckCostPerKmEur;
        private BigDecimal freightForwarderFlatCostEur;
        private BigDecimal tollCostEur;
        private MarginMode targetMarginMode;
        private BigDecimal targetMarginValue;
        private BigDecimal plannedPurchasePricePerTonEur;

        public Builder originCountry(CountryCode originCountry) {
            this.originCountry = originCountry;
            return this;
        }

        public Builder destinationCountry(CountryCode destinationCountry) {
            this.destinationCountry = destinationCountry;
            return this;
        }

        public Builder weightTons(BigDecimal weightTons) {
            this.weightTons = weightTons;
            return this;
        }

        public Builder priceInput(PriceInput priceInput) {
            this.priceInput = priceInput;
            return this;
        }

        public Builder qualityDeductionType(DeductionType qualityDeductionType) {
            this.qualityDeductionType = qualityDeductionType;
            return this;
        }

        public Builder qualityDeductionValue(BigDecimal qualityDeductionValue) {
            this.qualityDeductionValue = qualityDeductionValue;
            return this;
        }

        public Builder transportMode(TransportMode transportMode) {
            this.transportMode = transportMode;
            return this;
        }

        public Builder distanceKm(BigDecimal distanceKm) {
            this.distanceKm = distanceKm;
            return this;
        }

        public Builder roundTrip(boolean roundTrip) {
            this.roundTrip = roundTrip;
            return this;
        }

        public Builder truckCostPerKmEur(BigDecimal truckCostPerKmEur) {
            this.truckCostPerKmEur = truckCostPerKmEur;
            return this;
        }

        public Builder freightForwarderFlatCostEur(BigDecimal freightForwarderFlatCostEur) {
            this.freightForwarderFlatCostEur = freightForwarderFlatCostEur;
            return this;
        }

        public Builder tollCostEur(BigDecimal tollCostEur) {
            this.tollCostEur = tollCostEur;
            return this;
        }

        public Builder targetMarginMode(MarginMode targetMarginMode) {
            this.targetMarginMode = targetMarginMode;
            return this;
        }

        public Builder targetMarginValue(BigDecimal targetMarginValue) {
            this.targetMarginValue = targetMarginValue;
            return this;
        }

        public Builder plannedPurchasePricePerTonEur(BigDecimal plannedPurchasePricePerTonEur) {
            this.plannedPurchasePricePerTonEur = plannedPurchasePricePerTonEur;
            return this;
        }

        public MarginCalculationRequest build() {
            return new MarginCalculationRequest(
                    originCountry,
                    destinationCountry,
                    weightTons,
                    priceInput,
                    qualityDeductionType,
                    qualityDeductionValue,
                    transportMode,
                    distanceKm,
                    roundTrip,
                    truckCostPerKmEur,
                    freightForwarderFlatCostEur,
                    tollCostEur,
                    targetMarginMode,
                    targetMarginValue,
                    plannedPurchasePricePerTonEur
            );
        }
    }
}
