package com.scrapmetal.margincalc.service.external.routing;

import com.scrapmetal.margincalc.config.AppProperties;
import com.scrapmetal.margincalc.domain.CountryCode;
import com.scrapmetal.margincalc.domain.RouteDistanceCache;
import com.scrapmetal.margincalc.repository.RouteDistanceCacheRepository;
import com.scrapmetal.margincalc.service.external.ExternalApiException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Locale;
import java.util.Optional;

@Service
public class RouteDistanceService {

    private static final Logger log = LoggerFactory.getLogger(RouteDistanceService.class);

    private final AppProperties appProperties;
    private final OpenRouteServiceClient orsClient;
    private final RouteDistanceCacheRepository cacheRepository;

    public RouteDistanceService(
            AppProperties appProperties,
            OpenRouteServiceClient orsClient,
            RouteDistanceCacheRepository cacheRepository
    ) {
        this.appProperties = appProperties;
        this.orsClient = orsClient;
        this.cacheRepository = cacheRepository;
    }

    @Transactional
    public RouteDistanceResult resolveDistance(
            CountryCode originCountry,
            String pickupLocation,
            CountryCode destinationCountry,
            String destinationLocation,
            Coordinates knownDestinationCoordinates
    ) {
        if (originCountry == null || destinationCountry == null
                || pickupLocation == null || pickupLocation.isBlank()
                || destinationLocation == null || destinationLocation.isBlank()) {
            return RouteDistanceResult.unavailable("Bitte Abhol- und Zielort angeben oder Kilometer manuell eintragen.");
        }

        String normalizedOrigin = normalizeQuery(pickupLocation);
        String normalizedDestination = normalizeQuery(destinationLocation);

        Optional<RouteDistanceCache> cached = cacheRepository
                .findByOriginCountryAndOriginQueryNormalizedAndDestinationCountryAndDestinationQueryNormalized(
                        originCountry, normalizedOrigin, destinationCountry, normalizedDestination
                );
        if (cached.isPresent()) {
            RouteDistanceCache hit = cached.get();
            return RouteDistanceResult.fromCache(hit.getDistanceKm(), hit.getDurationMinutes());
        }

        String apiKey = appProperties.apis().openrouteservice().apiKey();
        if (apiKey == null || apiKey.isBlank()) {
            return RouteDistanceResult.unavailable(
                    "OpenRouteService API-Key nicht konfiguriert – bitte Kilometer manuell eingeben."
            );
        }

        try {
            Optional<Coordinates> originCoords = orsClient.geocode(originCountry, pickupLocation);
            if (originCoords.isEmpty()) {
                return RouteDistanceResult.unavailable(
                        "Abholort konnte nicht gefunden werden – bitte Kilometer manuell eingeben."
                );
            }

            Coordinates destinationCoords = knownDestinationCoordinates;
            if (destinationCoords == null) {
                Optional<Coordinates> geocodedDest = orsClient.geocode(destinationCountry, destinationLocation);
                if (geocodedDest.isEmpty()) {
                    return RouteDistanceResult.unavailable(
                            "Zielort konnte nicht gefunden werden – bitte Kilometer manuell eingeben."
                    );
                }
                destinationCoords = geocodedDest.get();
            }

            RouteSummary summary = orsClient.calculateHgvRoute(originCoords.get(), destinationCoords);
            cacheRepository.save(new RouteDistanceCache(
                    originCountry,
                    normalizedOrigin,
                    destinationCountry,
                    normalizedDestination,
                    summary.distanceKm(),
                    summary.durationMinutes(),
                    Instant.now()
            ));

            return RouteDistanceResult.fromApi(summary.distanceKm(), summary.durationMinutes());
        } catch (ExternalApiException ex) {
            log.warn("OpenRouteService lookup failed: {}", ex.getMessage());
            return RouteDistanceResult.unavailable(
                    "LKW-Routenberechnung aktuell nicht erreichbar – bitte Kilometer manuell eingeben."
            );
        }
    }

    public Optional<Coordinates> geocodeLocation(CountryCode countryCode, String locationQuery) {
        String apiKey = appProperties.apis().openrouteservice().apiKey();
        if (apiKey == null || apiKey.isBlank() || locationQuery == null || locationQuery.isBlank()) {
            return Optional.empty();
        }
        try {
            return orsClient.geocode(countryCode, locationQuery);
        } catch (ExternalApiException ex) {
            log.warn("Geocoding failed for {} {}: {}", countryCode, locationQuery, ex.getMessage());
            return Optional.empty();
        }
    }

    static String normalizeQuery(String query) {
        return query.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }
}
