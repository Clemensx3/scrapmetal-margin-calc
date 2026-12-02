# Stage 4: Externe APIs & Caching (MetalpriceAPI & OpenRouteService)

## 1. Was wurde implementiert?

In Stage 4 wurden beide externen API-Anbindungen inklusive Free-Tier-Schutz, PostgreSQL-Caching, Rate-Limit-Schutz und fehlertoleranten Fallbacks umgesetzt:

### A. MetalpriceAPI (Rohstoff-/Börsenkurse)
- **`MetalPriceApiClient` (`service/external/metalprice`):**
  - Ruft über Spring `RestClient` (mit 5 s Connect- und 8 s Read-Timeout) `GET /v1/latest?api_key=...&base=EUR&currencies=...` ab.
  - Unterstützt sowohl direkte Kursschlüssel (`EURXCU` = EUR pro Einheit) als auch invertierte Schlüssel (`XCU` = Einheiten pro EUR via `1 / rate`).
  - Rechnet die gelieferte Gewichtseinheit sauber über `MetalPriceUnit` auf **EUR pro metrische Tonne (1.000 kg)** um (`OUNCE` = `35.273,96195 oz/t` als Standard für Industriemetalle im Free-Tier, konfigurierbar auf `TROY_OUNCE`, `KILOGRAM`, `METRIC_TON` über `METALPRICE_API_UNIT`).
- **`MetalPriceSyncService`:**
  - `@Scheduled(cron = "${app.apis.metalprice.sync-cron}")` (Standard: 2× täglich um 07:00 und 14:00 Uhr) liest alle aktiven `MetalType.exchangeSymbol`-Werte aus PostgreSQL, holt aktuelle Kurse und speichert sie als neue `MetalPriceSnapshot`-Einträge (`source = METALPRICE_API`).
  - **Free-Tier-Schutz bei Benutzeraktionen:** `getLatestCachedPrice(symbol)` liest ausschließlich aus PostgreSQL – **keine** Live-API-Calls beim Tippen im Kalkulator.
  - **Manueller Refresh mit Cooldown:** `triggerManualSync()` schützt das Kontingent durch eine konfigurierbare Sperrzeit (`min-manual-refresh-interval-seconds`, Standard: 300 s).
  - **Fehlertoleranz:** Bei fehlendem API-Key (`demo`-Profil) greift `FALLBACK_USED`; bei HTTP 429/5xx oder Netzwerkfehlern bleiben vorhandene DB-Kurse vollständig intakt.

### B. OpenRouteService (Geocoding & LKW-Routing `driving-hgv`)
- **Flyway-Migration `V3__create_route_distance_cache.sql` + `RouteDistanceCache` / `RouteDistanceCacheRepository`:**
  - Persistenter PostgreSQL-Distanz-Cache je `(origin_country, origin_query_normalized, destination_country, destination_query_normalized)` inkl. Distanz (km) und Fahrzeit (Minuten).
- **`OpenRouteServiceClient` (`service/external/routing`):**
  - **Geocoding (Pelias):** `GET /geocode/search?api_key=...&text=...&size=1&boundary.country=...` löst `PLZ/Ort + Land` zu `Coordinates(lat, lon)` auf (korrekte GeoJSON-Umrechnung `[lon, lat] → (lat, lon)`).
  - **LKW-Routing (`driving-hgv`):** `POST /v2/directions/driving-hgv/json` mit `Authorization`-Header ermittelt reale LKW-Strecken und rechnet Meter in km (`BigDecimal`, 2 Nachkommastellen) sowie Sekunden in Minuten um.
- **`RouteDistanceService`:**
  - Normalisiert Suchbegriffe (Trim, Mehrfachleerzeichen, Kleinschreibung) und prüft zuerst den PostgreSQL-Cache (`fromCache = true` → **0 externe API-Calls**).
  - Nutzt bekannte Abnehmer-Koordinaten (`Buyer.latitude`/`longitude`) direkt und spart dadurch 50 % der Geocoding-Aufrufe.
  - Bei fehlendem Key, unbekannter PLZ oder API-Ausfall (z. B. HTTP 503) wird kein Absturz ausgelöst, sondern ein strukturiertes `RouteDistanceResult.unavailable(...)` mit Warnhinweis geliefert, sodass der Händler die Kilometer manuell eingeben kann.

## 2. Ablauf & Caching-Architektur

```mermaid
flowchart LR
    Sched["@Scheduled (2x täglich)"] --> MPS["MetalPriceSyncService"]
    MPS -->|"GET /v1/latest"| MPAPI["MetalpriceAPI"]
    MPS -->|"Speichert Snapshot"| PG[("PostgreSQL")]
    Calc["Kalkulator (UI)"] -->|"Nur DB-Read"| PG

    Calc --> RDS["RouteDistanceService"]
    RDS -->|"1. Cache-Lookup"| PG
    RDS -->|"2. Cache-Miss: Geocode + HGV"| ORS["OpenRouteService"]
    RDS -->|"3. Cache-Save"| PG
    RDS -->|"Fallback bei Fehler"| Manual["Manuelle km-Eingabe"]
```

## 3. Technische Entscheidungen & Begründungen

| Entscheidung | Begründung |
| :--- | :--- |
| **Konfigurierbare Gewichtseinheit (`MetalPriceUnit`)** | MetalpriceAPI liefert Industriemetalle im Free-Tier in Unzen, im Paid-Tier optional in Kilogramm. Über `METALPRICE_API_UNIT` lässt sich der Tarifwechsel ohne Code-Änderung abbilden. |
| **Persistenter Routen-Cache in PostgreSQL (`V3`)** | Im Gegensatz zu einem reinen In-Memory-Cache überlebt der Routen-Cache Neustarts/Deployments und schont das OpenRouteService-Kontingent dauerhaft. |
| **Wiederverwendung gespeicherter Abnehmer-Koordinaten** | Stamm-Abnehmer ändern ihre Adresse kaum; das einmalige Geocoding beim Anlegen halbiert die ORS-Geocoding-Last pro Baustellen-Anfrage. |
| **Kurze HTTP-Timeouts (5 s Connect / 8 s Read) + strukturiertes Fallback-Objekt** | Auf Baustellen mit schlechtem Mobilfunk darf ein langsamer Drittanbieter niemals die App blockieren. |
| **WireMock (`wiremock-standalone`) statt gemockter Java-Clients** | Testet die komplette reale HTTP-Schicht inkl. Query-Parametern, `Authorization`-Headern, JSON-Deserialisierung, HTTP 429/503 und DB-Persistenz – bei 0 Verbrauch echter API-Kontingente. |

## 4. Tests & Verifikation (TDD)

Alle 7 neuen Integrationstests wurden vor der Implementierung geschrieben und blieben unverändert:

1. **`MetalPriceSyncIntegrationTests`** (WireMock + Testcontainers, 3 Tests):
   - Live-Abruf (`EURXCU` direkt + `ALU` invertiert), Umrechnung auf `€/t` (`8850,00` / `2350,00`), DB-Persistenz, reiner DB-Read ohne Zusatz-HTTP-Call.
   - HTTP `429 Rate Limit`: fehlertoleranter Abbruch (`FAILED`), bestehender DB-Cache bleibt erhalten.
   - Cooldown-Schutz bei wiederholtem manuellem Sync (`SYNCED` → `RATE_LIMITED`, nur 1 HTTP-Call).
2. **`RouteDistanceServiceIntegrationTests`** (WireMock + Testcontainers, 3 Tests):
   - Abholort-Geocoding + `driving-hgv`-Routing mit gespeicherten Abnehmer-Koordinaten + normalisierter DB-Cache-Hit beim 2. Aufruf (nur 1 Geocode-, 1 Routing-Call).
   - Geocoding beider Endpunkte bei unbekannten Zielkoordinaten.
   - Graceful Fallback (`available = false`) bei unbekanntem Ort (`features: []`, 0 Routing-Calls) und bei HTTP `503`.
3. **`ExternalApiFallbackWithoutKeysTests`** (`demo`-Profil ohne API-Keys, 1 Test):
   - Prüft `FALLBACK_USED` inkl. gecachter Demo-Kurse sowie sauberen manuellen Distanz-Fallback ohne API-Keys.

### Tests ausführen
```bash
# Nur Stage-4-Tests
./mvnw test -Dtest="MetalPriceSyncIntegrationTests,RouteDistanceServiceIntegrationTests,ExternalApiFallbackWithoutKeysTests"

# Komplette Testsuite (Stages 1–4)
./mvnw test
```

Erwartetes Ergebnis: **34 Tests grün** (Stage 1: 6, Stage 2: 13, Stage 3: 8, Stage 4: 7).
