-- Stage 2: Core domain schema (structure only, zero real business data)

CREATE TABLE app_users (
    id            BIGSERIAL PRIMARY KEY,
    username      VARCHAR(100) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    role          VARCHAR(30)  NOT NULL,
    enabled       BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_app_users_username UNIQUE (username)
);

CREATE TABLE metal_types (
    id                      BIGSERIAL PRIMARY KEY,
    code                    VARCHAR(50)   NOT NULL,
    name                    VARCHAR(120)  NOT NULL,
    exchange_symbol         VARCHAR(20),
    default_exchange_factor NUMERIC(6, 4) NOT NULL DEFAULT 1.0000,
    active                  BOOLEAN       NOT NULL DEFAULT TRUE,
    created_at              TIMESTAMPTZ   NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_metal_types_code UNIQUE (code),
    CONSTRAINT uq_metal_types_name UNIQUE (name),
    CONSTRAINT chk_metal_types_factor_positive CHECK (default_exchange_factor > 0)
);

CREATE TABLE buyers (
    id           BIGSERIAL PRIMARY KEY,
    name         VARCHAR(150) NOT NULL,
    country_code VARCHAR(10)  NOT NULL,
    postal_code  VARCHAR(20)  NOT NULL,
    city         VARCHAR(120) NOT NULL,
    latitude     NUMERIC(9, 6),
    longitude    NUMERIC(9, 6),
    notes        VARCHAR(500),
    active       BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_buyers_name_country_city UNIQUE (name, country_code, city)
);

CREATE INDEX idx_buyers_country_active ON buyers (country_code, active);

CREATE TABLE buyer_prices (
    id                         BIGSERIAL PRIMARY KEY,
    buyer_id                   BIGINT      NOT NULL REFERENCES buyers (id) ON DELETE CASCADE,
    metal_type_id              BIGINT      NOT NULL REFERENCES metal_types (id) ON DELETE CASCADE,
    pricing_mode               VARCHAR(30) NOT NULL,
    fixed_price_per_ton_eur    NUMERIC(12, 2),
    exchange_offset_eur_per_ton NUMERIC(12, 2),
    exchange_factor            NUMERIC(6, 4),
    updated_at                 TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_buyer_prices_buyer_metal UNIQUE (buyer_id, metal_type_id)
);

CREATE TABLE metal_price_snapshots (
    id                BIGSERIAL PRIMARY KEY,
    symbol            VARCHAR(20)    NOT NULL,
    price_per_ton_eur NUMERIC(12, 2) NOT NULL,
    source            VARCHAR(50)    NOT NULL,
    fetched_at        TIMESTAMPTZ    NOT NULL,
    CONSTRAINT chk_metal_price_snapshots_positive CHECK (price_per_ton_eur > 0)
);

CREATE INDEX idx_metal_price_snapshots_symbol_fetched
    ON metal_price_snapshots (symbol, fetched_at DESC);

CREATE TABLE global_settings (
    id                       BIGINT PRIMARY KEY,
    truck_cost_per_km_eur    NUMERIC(10, 2) NOT NULL,
    default_round_trip       BOOLEAN        NOT NULL DEFAULT TRUE,
    default_min_margin_mode  VARCHAR(30)    NOT NULL,
    default_min_margin_value NUMERIC(12, 2) NOT NULL,
    updated_at               TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_global_settings_singleton CHECK (id = 1),
    CONSTRAINT chk_global_settings_truck_cost CHECK (truck_cost_per_km_eur >= 0)
);

CREATE TABLE toll_rules (
    id                  BIGSERIAL PRIMARY KEY,
    origin_country      VARCHAR(10)    NOT NULL,
    destination_country VARCHAR(10)    NOT NULL,
    toll_eur            NUMERIC(10, 2) NOT NULL,
    description         VARCHAR(200),
    CONSTRAINT uq_toll_rules_country_pair UNIQUE (origin_country, destination_country),
    CONSTRAINT chk_toll_rules_non_negative CHECK (toll_eur >= 0)
);

CREATE TABLE deal_calculations (
    id                                 BIGSERIAL PRIMARY KEY,
    created_at                         TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    origin_country                     VARCHAR(10)    NOT NULL,
    pickup_location                    VARCHAR(150)   NOT NULL,
    destination_country                VARCHAR(10)    NOT NULL,
    buyer_id                           BIGINT REFERENCES buyers (id) ON DELETE SET NULL,
    buyer_name_snapshot                VARCHAR(150)   NOT NULL,
    metal_type_id                      BIGINT REFERENCES metal_types (id) ON DELETE SET NULL,
    metal_name_snapshot                VARCHAR(120)   NOT NULL,
    weight_tons                        NUMERIC(10, 3) NOT NULL,
    quality_deduction_type             VARCHAR(20),
    quality_deduction_value            NUMERIC(12, 2),
    transport_mode                     VARCHAR(30)    NOT NULL,
    distance_km                        NUMERIC(10, 2),
    round_trip                         BOOLEAN        NOT NULL DEFAULT TRUE,
    transport_cost_eur                 NUMERIC(12, 2) NOT NULL,
    toll_cost_eur                      NUMERIC(12, 2) NOT NULL,
    target_margin_mode                 VARCHAR(30)    NOT NULL,
    target_margin_value                NUMERIC(12, 2) NOT NULL,
    effective_sell_price_per_ton_eur   NUMERIC(12, 2) NOT NULL,
    net_revenue_eur                    NUMERIC(14, 2) NOT NULL,
    max_purchase_price_per_ton_eur     NUMERIC(12, 2) NOT NULL,
    max_purchase_price_total_eur       NUMERIC(14, 2) NOT NULL,
    offered_purchase_price_per_ton_eur NUMERIC(12, 2),
    expected_net_profit_eur            NUMERIC(14, 2) NOT NULL,
    cross_border                       BOOLEAN        NOT NULL DEFAULT FALSE,
    status                             VARCHAR(20)    NOT NULL DEFAULT 'OPEN',
    notes                              VARCHAR(500),
    CONSTRAINT chk_deal_calculations_weight_positive CHECK (weight_tons > 0)
);

CREATE INDEX idx_deal_calculations_created_at ON deal_calculations (created_at DESC);
CREATE INDEX idx_deal_calculations_status_created_at ON deal_calculations (status, created_at DESC);
