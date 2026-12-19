CREATE TABLE parking_session (
    id              UUID          PRIMARY KEY,
    license_plate   VARCHAR(10)   NOT NULL,
    vehicle_type    VARCHAR(20)   NOT NULL,
    entry_time      TIMESTAMPTZ   NOT NULL,
    exit_time       TIMESTAMPTZ,
    amount_charged  NUMERIC(12,2),
    status          VARCHAR(20)   NOT NULL,
    version         BIGINT        NOT NULL DEFAULT 0,
    CONSTRAINT ck_parking_session_status
        CHECK (status IN ('ACTIVE', 'COMPLETED', 'CANCELLED')),
    CONSTRAINT ck_parking_session_vehicle
        CHECK (vehicle_type IN ('MOTORCYCLE', 'CAR', 'PICKUP', 'VAN', 'TRUCK')),
    CONSTRAINT ck_parking_session_exit
        CHECK (exit_time IS NULL OR exit_time >= entry_time),
    CONSTRAINT ck_parking_session_completed
        CHECK (status <> 'COMPLETED' OR (exit_time IS NOT NULL AND amount_charged IS NOT NULL))
);

CREATE UNIQUE INDEX uq_parking_session_active_plate
    ON parking_session (license_plate) WHERE status = 'ACTIVE';

CREATE INDEX ix_parking_session_entry_time ON parking_session (entry_time);
CREATE INDEX ix_parking_session_exit_time  ON parking_session (exit_time) WHERE exit_time IS NOT NULL;
