package com.scrapmetal.margincalc.repository;

import com.scrapmetal.margincalc.domain.CountryCode;
import com.scrapmetal.margincalc.domain.RouteDistanceCache;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RouteDistanceCacheRepository extends JpaRepository<RouteDistanceCache, Long> {

    Optional<RouteDistanceCache> findByOriginCountryAndOriginQueryNormalizedAndDestinationCountryAndDestinationQueryNormalized(
            CountryCode originCountry,
            String originQueryNormalized,
            CountryCode destinationCountry,
            String destinationQueryNormalized
    );
}
