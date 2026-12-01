# Stage 2: Domänenmodell, Datenbankschema & Profile (`demo` vs. `prod`)

## 1. Was wurde implementiert?

In Stage 2 wurde das vollständige Fachdatenmodell in PostgreSQL (über Flyway) sowie in Java (JPA-Entities, Enums und Spring-Data-Repositories) umgesetzt und die strikte Profil-Trennung zwischen Demo- und Produktivbetrieb realisiert:

- **Flyway-Schema-Migration (`src/main/resources/db/migration/V2__create_core_tables.sql`):**
  - Erstellt ausschließlich Tabellenstrukturen, Constraints und Indizes – **keinerlei Echt- oder Musterdaten** im SQL-Skript.
  - 8 Kerntabellen: `app_users`, `metal_types`, `buyers`, `buyer_prices`, `metal_price_snapshots`, `global_settings`, `toll_rules`, `deal_calculations`.
- **Domänen-Enums (`com.scrapmetal.margincalc.domain`):**
  - `CountryCode` (`DE`, `AT`, `IT`, Nachbarländer, `OTHER`)
  - `PricingMode` (`FIXED_PRICE`, `EXCHANGE_OFFSET`, `EXCHANGE_FACTOR`)
  - `DeductionType` (`PERCENT`, `EUR_PER_TON`)
  - `TransportMode` (`OWN_TRUCK`, `FREIGHT_FORWARDER`)
  - `MarginMode` (`EUR_TOTAL`, `PERCENT_OF_REVENUE`)
  - `DealStatus` (`OPEN`, `PURCHASED`, `REJECTED`)
  - `UserRole` (`ADMIN`, `USER`)
- **JPA-Entities & Spring-Data-Repositories (`domain` / `repository`):**
  - `AppUser` / `AppUserRepository`: Single-User-/Admin-Konto mit `BCrypt`-Hash.
  - `MetalType` / `MetalTypeRepository`: Metallsorten mit optionalem Börsen-Referenzsymbol (`exchange_symbol`, z. B. `XCU`) und jederzeit anpassbarem Standardfaktor (`default_exchange_factor`, z. B. `0.4500` für Kabelschrott).
  - `Buyer` / `BuyerRepository`: Abnehmer in DE, AT, IT inkl. optional gespeicherter Koordinaten (`latitude`/`longitude`) für schnelleres Routing.
  - `BuyerPrice` / `BuyerPriceRepository`: Individuelle Abnehmerpreise je Metallsorte (Factory-Methoden `fixedPrice`, `exchangeOffset`, `exchangeFactor`) mit Unique-Constraint `(buyer_id, metal_type_id)`.
  - `MetalPriceSnapshot` / `MetalPriceSnapshotRepository`: Historisierter Börsenkurs-Cache je Symbol (`findTopBySymbolOrderByFetchedAtDesc`).
  - `GlobalSettings` / `GlobalSettingsRepository`: Singleton-Einstellungen (`id = 1` per DB-`CHECK`-Constraint erzwungen) für LKW-€/km, Standard-Rückfahrt (`default_round_trip = true`) und Standard-Mindestmarge.
  - `TollRule` / `TollRuleRepository`: Maut-/Transitpauschalen je Länder-Paar (`origin_country`, `destination_country`) mit Unique-Constraint.
  - `DealCalculation` / `DealCalculationRepository`: Gespeicherte Vor-Ort-Angebote (Merkliste) inkl. denormalisierter Namens-Snapshots (`buyer_name_snapshot`, `metal_name_snapshot`), gebotenem Preis, Notizen, `cross_border`-Flag und Status.
- **Profil-Bootstrapping & Passwort-Hashing (`bootstrap` / `config`):**
  - `BCryptPasswordEncoder`-Bean in `BaselineSecurityConfig`.
  - `DemoDataSeeder` (`@Profile("demo")`): Befüllt beim Start idempotent eine realistische, rein fiktive DE/AT/IT-Demo-Datenbasis (Demo-Login `demo`/`demo123`, 5 Metallsorten, 3 fiktive Abnehmer in München/Innsbruck/Brescia, alle 3 Preismodi, Fallback-Börsenkurse für `XCU`/`ALU`, globale Standardwerte, 9 Mautregeln und 2 Beispiel-Deals).
  - `ProdAdminInitializer` (`@Profile("prod")`): Legt ausschließlich den initialen Admin-Benutzer aus `ADMIN_USERNAME` / `ADMIN_PASSWORD` an (Fail-Fast bei leerem Passwort) und lässt alle fachlichen Tabellen komplett leer.

## 2. Datenmodell (Übersicht)

```mermaid
erDiagram
    buyers ||--o{ buyer_prices : "has"
    metal_types ||--o{ buyer_prices : "priced_in"
    buyers ||--o{ deal_calculations : "referenced_by"
    metal_types ||--o{ deal_calculations : "calculated_for"

    buyers {
        bigint id PK
        varchar name
        varchar country_code
        varchar postal_code
        varchar city
        numeric latitude
        numeric longitude
        boolean active
    }

    metal_types {
        bigint id PK
        varchar code UK
        varchar name UK
        varchar exchange_symbol
        numeric default_exchange_factor
        boolean active
    }

    buyer_prices {
        bigint id PK
        bigint buyer_id FK
        bigint metal_type_id FK
        varchar pricing_mode
        numeric fixed_price_per_ton_eur
        numeric exchange_offset_eur_per_ton
        numeric exchange_factor
    }

    metal_price_snapshots {
        bigint id PK
        varchar symbol
        numeric price_per_ton_eur
        varchar source
        timestamptz fetched_at
    }

    global_settings {
        bigint id PK
        numeric truck_cost_per_km_eur
        boolean default_round_trip
        varchar default_min_margin_mode
        numeric default_min_margin_value
    }

    toll_rules {
        bigint id PK
        varchar origin_country
        varchar destination_country
        numeric toll_eur
        varchar description
    }

    deal_calculations {
        bigint id PK
        varchar origin_country
        varchar destination_country
        bigint buyer_id FK
        bigint metal_type_id FK
        numeric weight_tons
        numeric max_purchase_price_per_ton_eur
        numeric offered_purchase_price_per_ton_eur
        numeric expected_net_profit_eur
        boolean cross_border
        varchar status
    }

    app_users {
        bigint id PK
        varchar username UK
        varchar password_hash
        varchar role
        boolean enabled
    }
```

## 3. Technische Entscheidungen & Begründungen

| Entscheidung | Begründung |
| :--- | :--- |
| **`BigDecimal` + PostgreSQL `NUMERIC(p, s)` für alle Geldbeträge, Gewichte & Faktoren** | Vermeidet Rundungsfehler von Gleitkommazahlen (`double`/`float`) in kaufmännischen Kalkulationen. |
| **Referenzsymbol + `default_exchange_factor` direkt an `MetalType`** | Mischsorten wie *Kabelschrott* oder *Messing* haben keinen eigenen Börsenkurs in der MetalpriceAPI. Über ein Referenzsymbol (z. B. `XCU`) und einen jederzeit änderbaren Faktor (z. B. `0.45`) bleiben sie flexibel kalkulierbar. |
| **3 explizite Preismodi an `BuyerPrice` + statische Factory-Methoden** | Verhindert inkonsistente Kombinationen (z. B. gleichzeitig Festpreis und Offset) und macht Code wie Tests klar lesbar. |
| **Denormalisierte Snapshots (`buyer_name_snapshot`, `metal_name_snapshot`) in `deal_calculations` + `ON DELETE SET NULL`** | Wenn ein Abnehmer oder eine Metallsorte später umbenannt oder entfernt wird, bleiben historische Vor-Ort-Angebote vollständig nachvollziehbar. |
| **Singleton-Constraint (`CHECK (id = 1)`) bei `global_settings`** | Garantiert auf Datenbankebene, dass stets genau ein globaler Einstellungsdatensatz existiert. |
| **Strikte Profil-Trennung (`@Profile("demo")` vs. `@Profile("prod")`)** | Verhindert zuverlässig, dass jemals Demo-Zugangsdaten oder Musterdaten in einer Produktions-Datenbank landen – und umgekehrt bleiben echte Geschäftsdaten vollständig außerhalb des Repositories. |
| **Idempotenz beider Initializer** | Mehrfache Neustarts der Anwendung erzeugen keine doppelten Benutzer, Stammdaten oder Beispiel-Deals. |

## 4. Tests & Verifikation (TDD)

Alle Stage-2-Tests wurden **vor** der Implementierung geschrieben und während der Umsetzung nicht mehr verändert:

1. **`DomainRepositoryIntegrationTests`** (`@ActiveProfiles("test")`, 8 Tests):
   - Prüft Speichern, Sortierung, Filterung und Unique-Constraints (`buyers`, `buyer_prices`, `toll_rules`), Abruf des jeweils aktuellsten `MetalPriceSnapshot`, `GlobalSettings`-Singleton sowie `DealCalculation`-Historie inkl. Status-Filter und `BigDecimal`-Präzision gegen echtes PostgreSQL 16 (Testcontainers).
2. **`DemoProfileSeedingTests`** (`@ActiveProfiles("demo")`, 3 Tests):
   - Prüft BCrypt-Hashing des Demo-Users (`demo`/`demo123`), Vollständigkeit der DE/AT/IT-Musterdaten (alle 3 Preismodi, Koordinaten, Mautregeln, Fallback-Kurse, Beispiel-Deals) und Idempotenz bei erneutem Seeder-Aufruf.
3. **`ProdProfileBootstrapTests`** (`@ActiveProfiles("prod")`, 2 Tests):
   - Prüft Erzeugung des Initial-Admin-Users aus Properties/ENV (BCrypt), Nicht-Existenz von `demo`, vollständig leere Fachtabellen (`count == 0`) und Idempotenz.

### Tests ausführen
```bash
./mvnw test
```

Erwartetes Ergebnis: **19 Tests grün** (6 aus Stage 1 + 13 aus Stage 2), `ddl-auto: validate` gegen Flyway `V1` + `V2` erfolgreich.
