# Stage 3: Kern-Kalkulationslogik (`MarginCalculationService`)

## 1. Was wurde implementiert?

In Stage 3 wurde die reine fachliche Kalkulations-Engine im Package `com.scrapmetal.margincalc.service.calculation` entwickelt – vollständig entkoppelt von Datenbank, HTTP-Clients und Web-Controllern:

- **`MarginCalculationService` (`@Service`):**
  - Führt die komplette Netto-Ankaufs- und Margenkalkulation strikt mit **`BigDecimal`** und kaufmännischer Rundung (`RoundingMode.HALF_UP`, 2 Nachkommastellen für EUR/km/%) durch.
- **Unveränderliche DTOs (Java 21 Records & Enums):**
  - `SellPriceSource`: kennzeichnet transparent die Preisquelle (`BUYER_FIXED_PRICE`, `BUYER_EXCHANGE_OFFSET`, `BUYER_EXCHANGE_FACTOR`, `EXCHANGE_REFERENCE`).
  - `PriceInput`: kapselt die Preisbasis inkl. sprechender Factory-Methoden (`fixedBuyerPrice`, `exchangeOffsetBuyerPrice`, `exchangeFactorBuyerPrice`, `exchangeReference`).
  - `MarginCalculationRequest`: vollständiger Eingabe-Record inkl. `Builder` (Standard `roundTrip = true`).
  - `MarginCalculationResult`: vollständiges Ergebnisobjekt inkl. Zwischensummen, Ziel- & Ist-Marge, Wirtschaftlichkeits-Flag (`economicallyViable`) und Compliance-Hinweis (`crossBorder`, `complianceNotice`).

## 2. Abgebildete Berechnungsformeln (Netto / Reverse Charge)

Alle Beträge werden gemäß EU-B2B-Reverse-Charge-Verfahren konsequent **netto (ohne USt.)** berechnet:

### Schritt 1: Basis-Verkaufspreis (€/t)
Individuelle Abnehmerpreise haben Vorrang vor dem reinen Börsenrichtwert:
1. **`FIXED_PRICE`:** $\text{Basispreis} = \text{Abnehmer-Festpreis (€/t)}$
2. **`EXCHANGE_OFFSET`:** $\text{Basispreis} = \text{Börsenkurs (€/t)} + \text{Offset (€/t)}$ (z. B. `XCU - 220 €/t`)
3. **`EXCHANGE_FACTOR`:** $\text{Basispreis} = \text{Börsenkurs (€/t)} \times \text{Faktor}$ (Abnehmer-Faktor hat Vorrang, sonst `MetalType.defaultExchangeFactor`)
4. **Börsenkurs-Basis (ohne Abnehmerpreis):** $\text{Basispreis} = \text{Börsenkurs (€/t)} \times \text{defaultExchangeFactor}$

### Schritt 2: Qualitäts-/Reinheitsabschlag & Netto-Verkaufserlös
- **Prozentual (`PERCENT`):** $\text{Abschlag/t} = \text{Basispreis} \times \frac{\text{Prozent}}{100}$
- **Pauschal (`EUR_PER_TON`):** $\text{Abschlag/t} = \text{Betrag (€/t)}$
- $\text{Effektiver Verkaufspreis/t} = \max(0,\; \text{Basispreis} - \text{Abschlag/t})$
- $\text{Netto-Verkaufserlös} = \text{Effektiver Verkaufspreis/t} \times \text{Gewicht (t)}$

### Schritt 3: Logistik- & Mautkosten
- **Eigener LKW (`OWN_TRUCK`):**
  - $\text{Effektive Distanz} = \text{Distanz} \times 2$ bei Hin- & Rückfahrt (`roundTrip = true`), sonst einfache Distanz.
  - $\text{Transportkosten} = \text{Effektive Distanz} \times \text{LKW-Kostensatz (€/km)}$
- **Spedition (`FREIGHT_FORWARDER`):**
  - $\text{Transportkosten} = \text{Speditionspauschale (€)}$
- $\text{Gesamtlogistik} = \text{Transportkosten} + \text{Maut-/Transitkosten}$

### Schritt 4: Zielmarge & Maximaler Einkaufspreis
- **`EUR_TOTAL`:** $\text{Zielmarge (€)} = \text{Betrag (€ gesamt)}$
- **`PERCENT_OF_REVENUE`:** $\text{Zielmarge (€)} = \text{Netto-Verkaufserlös} \times \frac{\text{Prozent}}{100}$
- $\text{Max. Einkauf gesamt} = \text{Netto-Verkaufserlös} - \text{Gesamtlogistik} - \text{Zielmarge}$
- $\text{Max. Einkauf/t} = \frac{\text{Max. Einkauf gesamt}}{\text{Gewicht (t)}}$
- `economicallyViable = maxPurchasePriceTotalEur > 0`

### Schritt 5: Optionaler geplanter Einkaufspreis → Tatsächliche Nettomarge
Wird ein geplanter/gebotener Einkaufspreis (`plannedPurchasePricePerTonEur`) angegeben:
- $\text{Geplanter Einkauf gesamt} = \text{Geplanter Einkauf/t} \times \text{Gewicht (t)}$
- $\text{Tatsächlicher Reingewinn} = \text{Netto-Verkaufserlös} - \text{Gesamtlogistik} - \text{Geplanter Einkauf gesamt}$
- $\text{Tatsächliche Nettomarge (\%)} = \frac{\text{Tatsächlicher Reingewinn}}{\text{Netto-Verkaufserlös}} \times 100$
- `meetsTargetMargin = actualNetProfitEur >= targetMarginEur`

### Schritt 6: Grenzüberschreitender Compliance-Hinweis
Sobald `originCountry != destinationCountry` (oder eines der Länder `OTHER` ist), wird `crossBorder = true` gesetzt und der Pflichthinweis ausgegeben:
> *„EU-B2B Reverse Charge & Transportdokumente CMR / Anhang VII beachten“*

## 3. Technische Entscheidungen & Begründungen

| Entscheidung | Begründung |
| :--- | :--- |
| **Reine, zustandslose Service-Klasse ohne DB-/API-Abhängigkeiten** | Alle 8 Unit-Tests laufen in `< 10 ms` ohne Spring-Context oder Docker. Die Orchestrierung mit DB-Stammdaten und API-Clients erfolgt sauber in einer eigenen Fassade ab Stage 4/6. |
| **Unwirtschaftliche Deals werfen keine Exception (`economicallyViable = false`)** | Auf der Baustelle muss der Händler auch bei Kleinstmengen mit hohen Transportkosten sofort eine klare rote Warnung inkl. negativem Ergebnis sehen statt eines Serverfehlers. |
| **Clamping auf `0.00 €/t` bei zu hohem EUR/t-Qualitätsabschlag** | Verhindert negative Verkaufserlöse bei Tippfehlern während der HTMX-Live-Eingabe; gleichzeitig werden ungültige Werte (`weight <= 0`, `margin >= 100 %`, negative Beträge, fehlender Börsenkurs) strikt per `IllegalArgumentException` abgewiesen. |
| **Explizite Trennung `targetMarginEur` vs. `actualNetProfitEur` + `expectedNetProfitEur`** | Im UI lässt sich eindeutig zeigen, ob der geplante Einkaufspreis die Zielmarge erreicht, übertrifft oder unterschreitet – und bei fehlender Eingabe bleibt `expectedNetProfitEur = targetMarginEur`. |

## 4. Tests & Verifikation (TDD)

Die Unit-Testsuite `src/test/java/com/scrapmetal/margincalc/service/calculation/MarginCalculationServiceTest.java` wurde vollständig vor der Implementierung erstellt und nicht mehr verändert:

- Grenzüberschreitende Tour (`IT → DE`), `EXCHANGE_OFFSET`, 2 % Qualitätsabschlag, eigener LKW Hin- & Rückfahrt (`× 2`), 8 % Zielmarge vom Erlös + Reverse-Charge-/CMR-Hinweis.
- Speditionspauschale (`AT → IT`), `EXCHANGE_FACTOR` mit Fallback auf `MetalType.defaultExchangeFactor`, EUR/t-Abschlag, Zielmarge `EUR_TOTAL`.
- Inlands-Tour (`DE → DE`), `FIXED_PRICE`, einfache Strecke (`roundTrip = false`), geplanter Einkaufspreis unter Max-Preis → tatsächliche Nettomarge (€ & %), `meetsTargetMargin = true`, kein Cross-Border-Hinweis.
- Geplanter Einkaufspreis über Max-Preis (unter Zielmarge & Verlustszenario mit negativer Nettomarge).
- Reine Börsenkurs-Referenz (ohne Abnehmer) sowie individueller Abnehmer-Faktor, der den Standardfaktor überschreibt.
- Unwirtschaftliche Kleinstmenge (`0.1 t`) → `economicallyViable = false` + `OTHER`-Land als grenzüberschreitend.
- Qualitätsabschlag in EUR/t größer als Basispreis → Clamping auf `0.00 €/t`.
- Eingabevalidierungen (`weight <= 0`, fehlender Börsenkurs, `margin >= 100 %`, `deduction > 100 %`, negativer geplanter Einkaufspreis).

### Tests ausführen
```bash
# Nur Stage-3-Kalkulationstests (~0,01 s)
./mvnw test -Dtest=MarginCalculationServiceTest

# Komplette Testsuite (Stages 1–3)
./mvnw test
```

Erwartetes Ergebnis: **27 Tests grün** (6 aus Stage 1 + 13 aus Stage 2 + 8 aus Stage 3).
