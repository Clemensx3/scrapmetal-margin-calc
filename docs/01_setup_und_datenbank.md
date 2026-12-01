# Stage 1: Projekt-Setup, Repo-Hygiene & Datenbank-Infrastruktur

## 1. Was wurde implementiert?

In Stage 1 wurde das reproduzierbare Grundgerüst der Spring-Boot-Anwendung inklusive lokaler PostgreSQL-Infrastruktur, Secrets-Schutz und automatisierter Integrationstest-Pipeline aufgebaut:

- **Repo-Hygiene & Secrets-Schutz:**
  - `.gitignore` angelegt (schützt u. a. `.env`, lokale/produktive Spring-Profile, `projekt_spezifikation*.md`, Datenbank-Dumps und Build-Artefakte; Flyway-Migrationen unter `src/main/resources/db/migration/*.sql` bleiben versioniert).
  - Variablennamen in `.env` auf eindeutige Namen umgestellt (`METALPRICE_API_KEY`, `OPENROUTESERVICE_API_KEY`).
  - Vorlagen `.env.example` und `src/main/resources/application.example.yml` ohne sensible Werte bereitgestellt.
- **Maven- & Spring-Boot-Grundgerüst:**
  - `pom.xml` mit **Spring Boot 4.0.10**, **Java 21 Target** (`<maven.compiler.release>21</maven.compiler.release>`) und **Maven Wrapper (`./mvnw`)** (kein systemweit installiertes `mvn` nötig).
  - Starter für WebMVC, Data JPA, Flyway (`flyway-database-postgresql`), Spring Security, Thymeleaf (+ Spring Security Extras), Bean Validation, Actuator und PostgreSQL.
  - Basisklasse `ScrapmetalMarginCalcApplication` mit `@EnableScheduling` und `@EnableConfigurationProperties(AppProperties.class)`.
  - Typisierte Konfigurationsklasse `AppProperties` (Java Records) für Admin-Bootstrap und externe APIs (MetalpriceAPI, OpenRouteService).
  - Basis-Konfiguration `application.yml` und `application-demo.yml` (Standardprofil `demo`, automatischer optionaler `.env`-Import, `hibernate.ddl-auto=validate`, `open-in-view=false`, Actuator auf `/actuator/health` ohne Detail-Ausgabe begrenzt).
  - Minimale Sicherheitsbasis `BaselineSecurityConfig`: gibt ausschließlich `/actuator/health` frei; alle übrigen Endpunkte sind standardmäßig geschützt (Ausbau mit DB-Login und HTMX-CSRF erfolgt in Stage 5).
- **Datenbank-Infrastruktur:**
  - `docker-compose.yml` mit **PostgreSQL 16 (`postgres:16-alpine`)**, Healthcheck, persistentem Volume und Host-Port-Mapping **`5433:5432`**.
  - Erste Flyway-Migration `src/main/resources/db/migration/V1__init.sql` als verifizierte Baseline.
- **Automatisierte Tests (TDD – vor der Implementierung erstellt):**
  - `TestcontainersConfiguration`: zentral wiederverwendbarer `postgres:16-alpine`-Container über Spring Boots `@ServiceConnection`.
  - `ScrapmetalMarginCalcApplicationTests`: prüft Context-Start gegen PostgreSQL, erfolgreiche Flyway-Baseline-Migration (`V1`), JPA-/Hibernate-Sicherheitsdefaults (`validate`, `open-in-view=false`) und `AppProperties`-Binding im `demo`-Profil.
  - `ActuatorHardeningTests`: prüft Erreichbarkeit von `/actuator/health` ohne Detail-Leaks sowie Nicht-Erreichbarkeit sensibler Endpunkte (`/actuator/env`, `/actuator/beans`, `/actuator/configprops`, `/actuator/mappings`).

## 2. Technische Entscheidungen & Begründungen

| Entscheidung | Begründung |
| :--- | :--- |
| **Java 21 als Compiler-Release (`--release 21`) mit Spring Boot 4.0.10** | Entspricht der Spezifikation (Java 21 LTS als Zielplattform, z. B. für Docker `eclipse-temurin:21`), lässt sich aber problemlos lokal mit OpenJDK 25 bauen und ausführen. |
| **Maven Wrapper (`./mvnw`)** | Garantiert identische Maven-Version auf jedem Rechner und in CI/CD, ohne lokale Maven-Installation. |
| **Host-Port `5433` für PostgreSQL in `docker-compose.yml`** | Auf Port `5432` läuft bereits ein unabhängiger PostgreSQL-Container (`oop2_notebookdb`). Durch `5433:5432` (konfigurierbar über `DB_HOST_PORT`) bleiben beide Projekte konfliktfrei. |
| **Testcontainers (echtes PostgreSQL 16) statt H2** | Flyway-Migrationen, PostgreSQL-Datentypen (`NUMERIC`, Constraints) und JPA-Validierung werden in Tests gegen exakt dieselbe Datenbank-Engine geprüft wie im Betrieb. |
| **`ddl-auto: validate` + Flyway** | Verhindert unkontrollierte Schema-Änderungen durch Hibernate; jede Strukturänderung muss explizit als versionierte Flyway-Migration vorliegen. |
| **Actuator auf `health` (`show-details: never`) begrenzt** | Verhindert Preisgabe von Umgebungsvariablen, Beans oder Konfigurationen gemäß Sicherheitsanforderungen. |

## 3. Aufbau & Verifikation (Wie testen?)

### Projektstruktur (Stage 1)
```text
.
├── .env.example
├── .gitignore
├── docker-compose.yml
├── mvnw / mvnw.cmd / .mvn/
├── pom.xml
├── docs/
│   └── 01_setup_und_datenbank.md
└── src/
    ├── main/
    │   ├── java/com/scrapmetal/margincalc/
    │   │   ├── ScrapmetalMarginCalcApplication.java
    │   │   └── config/
    │   │       ├── AppProperties.java
    │   │       └── BaselineSecurityConfig.java
    │   └── resources/
    │       ├── application.yml
    │       ├── application-demo.yml
    │       ├── application.example.yml
    │       └── db/migration/
    │           └── V1__init.sql
    └── test/
        └── java/com/scrapmetal/margincalc/
            ├── TestcontainersConfiguration.java
            ├── ScrapmetalMarginCalcApplicationTests.java
            └── ActuatorHardeningTests.java
```

### Automatisierte Tests ausführen
Voraussetzung: Docker läuft (Testcontainers startet automatisch einen temporären PostgreSQL-16-Container).

```bash
./mvnw test
```

Erwartetes Ergebnis: **6 Tests grün** (`ScrapmetalMarginCalcApplicationTests`: 4, `ActuatorHardeningTests`: 2).

### Lokale Entwicklungsdatenbank starten / prüfen
```bash
docker compose up -d
docker compose ps
```

Die Datenbank ist anschließend lokal unter `localhost:5433` (`DB: scrapmetal_calc`, `User: scrapmetal`) erreichbar, ohne Port `5432` zu belegen.
