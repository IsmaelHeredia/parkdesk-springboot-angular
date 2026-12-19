CREATE TABLE tariff_policy (
    id                 INTEGER       PRIMARY KEY,
    tolerance_minutes  INTEGER       NOT NULL,
    fraction_minutes   INTEGER       NOT NULL,
    daily_cap_hours    INTEGER,
    rate_motorcycle    NUMERIC(12,2) NOT NULL,
    rate_car           NUMERIC(12,2) NOT NULL,
    rate_pickup        NUMERIC(12,2) NOT NULL,
    rate_van           NUMERIC(12,2) NOT NULL,
    rate_truck         NUMERIC(12,2) NOT NULL,
    updated_at         TIMESTAMPTZ   NOT NULL,
    CONSTRAINT ck_tariff_policy_single_row CHECK (id = 1),
    CONSTRAINT ck_tariff_policy_tolerance  CHECK (tolerance_minutes BETWEEN 0 AND 120),
    CONSTRAINT ck_tariff_policy_fraction   CHECK (fraction_minutes > 0 AND 60 % fraction_minutes = 0),
    CONSTRAINT ck_tariff_policy_cap        CHECK (daily_cap_hours IS NULL OR daily_cap_hours BETWEEN 1 AND 24),
    CONSTRAINT ck_tariff_policy_rates      CHECK (rate_motorcycle > 0 AND rate_car > 0 AND rate_pickup > 0
                                                  AND rate_van > 0 AND rate_truck > 0)
);
