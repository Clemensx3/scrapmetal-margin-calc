package com.scrapmetal.margincalc.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;

@Entity
@Table(name = "toll_rules")
public class TollRule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "origin_country", nullable = false, length = 10)
    private CountryCode originCountry;

    @Enumerated(EnumType.STRING)
    @Column(name = "destination_country", nullable = false, length = 10)
    private CountryCode destinationCountry;

    @Column(name = "toll_eur", nullable = false, precision = 10, scale = 2)
    private BigDecimal tollEur;

    @Column(name = "description", length = 200)
    private String description;

    protected TollRule() {
    }

    public TollRule(CountryCode originCountry, CountryCode destinationCountry, BigDecimal tollEur, String description) {
        this.originCountry = originCountry;
        this.destinationCountry = destinationCountry;
        this.tollEur = tollEur;
        this.description = description;
    }

    public Long getId() {
        return id;
    }

    public CountryCode getOriginCountry() {
        return originCountry;
    }

    public void setOriginCountry(CountryCode originCountry) {
        this.originCountry = originCountry;
    }

    public CountryCode getDestinationCountry() {
        return destinationCountry;
    }

    public void setDestinationCountry(CountryCode destinationCountry) {
        this.destinationCountry = destinationCountry;
    }

    public BigDecimal getTollEur() {
        return tollEur;
    }

    public void setTollEur(BigDecimal tollEur) {
        this.tollEur = tollEur;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}
