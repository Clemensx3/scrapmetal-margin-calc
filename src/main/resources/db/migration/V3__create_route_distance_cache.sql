-- Stage 4: Route distance cache for OpenRouteService free-tier protection

CREATE TABLE route_distance_cache (
    id                           BIGSERIAL PRIMARY KEY,
    origin_country               VARCHAR(10)    NOT NULL,
    origin_query_normalized      VARCHAR(160)   NOT NULL,
    destination_country          VARCHAR(10)    NOT NULL,
    destination_query_normalized VARCHAR(160)   NOT NULL,
    distance_km                  NUMERIC(10, 2) NOT NULL,
    duration_minutes             INTEGER,
    cached_at                    TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_route_distance_cache_key UNIQUE (
        origin_country,
        origin_query_normalized,
        destination_country,
        destination_query_normalized
    ),
    CONSTRAINT chk_route_distance_cache_non_negative CHECK (distance_km >= 0)
);
