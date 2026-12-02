package com.scrapmetal.margincalc.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "route_distance_cache")
public class RouteDistanceCache {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "origin_country", nullable = false, length = 10)
    private CountryCode originCountry;

    @Column(name = "origin_query_normalized", nullable = false, length = 160)
    private String originQueryNormalized;

    @Enumerated(EnumType.STRING)
    @Column(name = "destination_country", nullable = false, length = 10)
    private CountryCode destinationCountry;

    @Column(name = "destination_query_normalized", nullable = false, length = 160)
    private String destinationQueryNormalized;

    @Column(name = "distance_km", nullable = false, precision = 10, scale = 2)
    private BigDecimal distanceKm;

    @Column(name = "duration_minutes")
    private Integer durationMinutes;

    @Column(name = "cached_at", nullable = false)
    private Instant cachedAt;

    protected RouteDistanceCache() {
    }

    public RouteDistanceCache(
            CountryCode originCountry,
            String originQueryNormalized,
            CountryCode destinationCountry,
            String destinationQueryNormalized,
            BigDecimal distanceKm,
            Integer durationMinutes,
            Instant cachedAt
    ) {
        this.originCountry = originCountry;
        this.originQueryNormalized = originQueryNormalized;
        this.destinationCountry = destinationCountry;
        this.destinationQueryNormalized = destinationQueryNormalized;
        this.distanceKm = distanceKm;
        this.durationMinutes = durationMinutes;
        this.cachedAt = cachedAt != null ? cachedAt : Instant.now();
    }

    @PrePersist
    void onCreate() {
        if (this.cachedAt == null) {
            this.cachedAt = Instant.now();
        }
    }

    public Long getId() {
        return id;
    }

    public CountryCode getOriginCountry() {
        return originCountry;
    }

    public String getOriginQueryNormalized() {
        return originQueryNormalized;
    }

    public CountryCode getDestinationCountry() {
        return destinationCountry;
    }

    public String getDestinationQueryNormalized() {
        return destinationQueryNormalized;
    }

    public BigDecimal getDistanceKm() {
        return distanceKm;
    }

    public Integer getDurationMinutes() {
        return durationMinutes;
    }

    public Instant getCachedAt() {
        return cachedAt;
    }
}
