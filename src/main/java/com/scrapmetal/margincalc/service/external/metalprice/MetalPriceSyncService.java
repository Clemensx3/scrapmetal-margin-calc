package com.scrapmetal.margincalc.service.external.metalprice;

import com.scrapmetal.margincalc.config.AppProperties;
import com.scrapmetal.margincalc.domain.MetalPriceSnapshot;
import com.scrapmetal.margincalc.domain.MetalType;
import com.scrapmetal.margincalc.repository.MetalPriceSnapshotRepository;
import com.scrapmetal.margincalc.repository.MetalTypeRepository;
import com.scrapmetal.margincalc.service.external.ExternalApiException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

@Service
public class MetalPriceSyncService {

    private static final Logger log = LoggerFactory.getLogger(MetalPriceSyncService.class);
    private static final List<String> DEFAULT_SYMBOLS = List.of("XCU", "ALU");
    private static final String SOURCE_API = "METALPRICE_API";

    private final AppProperties appProperties;
    private final MetalPriceApiClient apiClient;
    private final MetalTypeRepository metalTypeRepository;
    private final MetalPriceSnapshotRepository snapshotRepository;
    private final AtomicReference<Instant> lastManualSyncAt = new AtomicReference<>();

    public MetalPriceSyncService(
            AppProperties appProperties,
            MetalPriceApiClient apiClient,
            MetalTypeRepository metalTypeRepository,
            MetalPriceSnapshotRepository snapshotRepository
    ) {
        this.appProperties = appProperties;
        this.apiClient = apiClient;
        this.metalTypeRepository = metalTypeRepository;
        this.snapshotRepository = snapshotRepository;
    }

    @Scheduled(cron = "${app.apis.metalprice.sync-cron}")
    @Transactional
    public MetalPriceSyncResult syncConfiguredMetals() {
        String apiKey = appProperties.apis().metalprice().apiKey();
        if (apiKey == null || apiKey.isBlank()) {
            if (appProperties.apis().metalprice().fallbackEnabled()) {
                return MetalPriceSyncResult.fallbackUsed(
                        "MetalpriceAPI-Key nicht gesetzt – gecachte Demo-/Fallback-Kurse bleiben aktiv."
                );
            }
            return MetalPriceSyncResult.skipped("MetalpriceAPI-Key ist nicht konfiguriert.");
        }

        List<String> symbols = resolveSymbolsToSync();
        try {
            Map<String, BigDecimal> pricesPerTon = apiClient.fetchLatestPricesPerTonEur(symbols);
            Instant now = Instant.now();
            int saved = 0;
            for (Map.Entry<String, BigDecimal> entry : pricesPerTon.entrySet()) {
                snapshotRepository.save(new MetalPriceSnapshot(
                        entry.getKey(),
                        entry.getValue(),
                        SOURCE_API,
                        now
                ));
                saved++;
            }
            log.info("Synchronized {} metal price snapshots from MetalpriceAPI.", saved);
            return MetalPriceSyncResult.synced(saved, now);
        } catch (ExternalApiException ex) {
            log.warn("MetalpriceAPI sync failed (keeping cached snapshots): {}", ex.getMessage());
            return MetalPriceSyncResult.failed(
                    "Börsenkurs-Abruf fehlgeschlagen – letzte gecachte Kurse bleiben aktiv."
            );
        }
    }

    @Transactional
    public MetalPriceSyncResult triggerManualSync() {
        long cooldownSeconds = appProperties.apis().metalprice().minManualRefreshIntervalSeconds();
        Instant now = Instant.now();
        Instant previous = lastManualSyncAt.get();
        if (previous != null && Duration.between(previous, now).getSeconds() < cooldownSeconds) {
            return MetalPriceSyncResult.rateLimited(
                    "Manueller Abruf erst nach Ablauf der Sperrzeit (" + cooldownSeconds + " s) wieder möglich."
            );
        }

        MetalPriceSyncResult result = syncConfiguredMetals();
        if (result.status() == MetalPriceSyncStatus.SYNCED) {
            lastManualSyncAt.set(now);
        }
        return result;
    }

    @Transactional(readOnly = true)
    public Optional<MetalPriceSnapshot> getLatestCachedPrice(String symbol) {
        if (symbol == null || symbol.isBlank()) {
            return Optional.empty();
        }
        return snapshotRepository.findTopBySymbolOrderByFetchedAtDesc(symbol.trim().toUpperCase());
    }

    private List<String> resolveSymbolsToSync() {
        List<String> dbSymbols = metalTypeRepository.findByActiveTrueOrderByNameAsc().stream()
                .map(MetalType::getExchangeSymbol)
                .filter(s -> s != null && !s.isBlank())
                .map(s -> s.trim().toUpperCase())
                .distinct()
                .sorted()
                .toList();
        return dbSymbols.isEmpty() ? DEFAULT_SYMBOLS : dbSymbols;
    }
}
