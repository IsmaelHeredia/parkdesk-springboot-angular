\set ON_ERROR_STOP on

BEGIN;

CREATE TABLE IF NOT EXISTS demo_session_ids (id UUID PRIMARY KEY);

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM demo_session_ids) THEN
        RAISE EXCEPTION 'Ya hay datos de demostración cargados. Borralos primero: bash tools/demo.sh clear';
    END IF;
END $$;

CREATE TEMP TABLE demo_policy ON COMMIT DROP AS
SELECT COALESCE(p.tolerance_minutes, 10) AS tol,
       COALESCE(p.fraction_minutes, 30) AS frac,
       CASE WHEN p.id IS NULL THEN 8 ELSE COALESCE(p.daily_cap_hours, 24) END AS cap
FROM (SELECT 1) AS one
LEFT JOIN tariff_policy p ON p.id = 1;

CREATE TEMP TABLE demo_rates ON COMMIT DROP AS
SELECT t.vt AS vehicle_type,
       COALESCE(
           CASE t.vt
               WHEN 'MOTORCYCLE' THEN p.rate_motorcycle
               WHEN 'CAR' THEN p.rate_car
               WHEN 'PICKUP' THEN p.rate_pickup
               WHEN 'VAN' THEN p.rate_van
               ELSE p.rate_truck
           END, t.def) AS rate
FROM (VALUES ('MOTORCYCLE', 1500), ('CAR', 2500), ('PICKUP', 3000), ('VAN', 3500), ('TRUCK', 5000)) AS t(vt, def)
LEFT JOIN tariff_policy p ON p.id = 1;

CREATE FUNCTION pg_temp.demo_fee(m integer, rate numeric) RETURNS numeric
LANGUAGE sql STABLE AS $$
    SELECT CASE
        WHEN m <= pol.tol THEN 0::numeric
        ELSE (m / 1440) * rate * pol.cap
             + LEAST(rate * pol.cap, rate * (ceil((m % 1440)::numeric / pol.frac) * pol.frac) / 60)
    END
    FROM demo_policy pol
$$;

CREATE FUNCTION pg_temp.demo_plate(k integer, vt text) RETURNS text
LANGUAGE sql IMMUTABLE AS $$
    SELECT CASE
        WHEN vt = 'MOTORCYCLE' AND k % 3 = 0 THEN
            lpad(((k * 53) % 900 + 100)::text, 3, '0')
            || chr(65 + (k * 7) % 26) || chr(65 + (k * 11) % 26) || chr(65 + (k * 13) % 26)
        WHEN vt = 'MOTORCYCLE' THEN
            chr(65 + (k * 5) % 26) || lpad(((k * 53) % 900 + 100)::text, 3, '0')
            || chr(65 + (k * 7) % 26) || chr(65 + (k * 11) % 26) || chr(65 + (k * 17) % 26)
        WHEN k % 4 = 0 THEN
            chr(65 + (k * 3) % 26) || chr(65 + (k * 7) % 26) || chr(65 + (k * 11) % 26)
            || lpad(((k * 37) % 900 + 100)::text, 3, '0')
        ELSE
            chr(65 + (k * 3) % 8) || chr(65 + (k * 7) % 26)
            || lpad(((k * 37) % 900 + 100)::text, 3, '0')
            || chr(65 + (k * 11) % 26) || chr(65 + (k * 13) % 26)
    END
$$;

WITH days AS (
    SELECT d AS back,
           ((now() AT TIME ZONE 'America/Argentina/Buenos_Aires')::date - d) AS day
    FROM generate_series(0, :days - 1) AS d
),
volume AS (
    SELECT back, day,
           GREATEST(8, round(
               52
               * CASE extract(isodow FROM day)::int WHEN 6 THEN 0.75 WHEN 7 THEN 0.45 ELSE 1 END
               * (0.85 + 0.15 * (:days - back)::numeric / :days)
               * (0.85 + random() * 0.3)))::int AS n
    FROM days
),
hour_w(h, w) AS (
    VALUES (6, 1), (7, 4), (8, 10), (9, 12), (10, 8), (11, 6), (12, 7), (13, 9), (14, 6),
           (15, 5), (16, 6), (17, 10), (18, 13), (19, 9), (20, 5), (21, 2), (22, 1)
),
slots AS (
    SELECT v.day, g
    FROM volume v
    CROSS JOIN LATERAL generate_series(1, v.n) AS g
),
picked AS (
    SELECT s.day, s.g, hr.h,
           random() AS r_type, random() AS r_stay1, random() AS r_stay2, random() AS r_short,
           random() AS r_x, random() AS r_min, random() AS r_sec, random() AS r_cancel, random() AS r_pool
    FROM slots s
    CROSS JOIN LATERAL (
        SELECT h FROM hour_w
        ORDER BY -ln(greatest(random(), 1e-9) + 0 * s.g) / w
        LIMIT 1
    ) AS hr
),
typed AS (
    SELECT p.*,
           CASE WHEN r_type < 0.58 THEN 'CAR'
                WHEN r_type < 0.75 THEN 'MOTORCYCLE'
                WHEN r_type < 0.87 THEN 'PICKUP'
                WHEN r_type < 0.95 THEN 'VAN'
                ELSE 'TRUCK' END AS vt
    FROM picked p
),
timed AS (
    SELECT t.*,
           CASE WHEN t.r_short < 0.06 THEN 3 + floor(t.r_x * 8)::int
                ELSE LEAST(720, GREATEST(11, round(
                         exp(4.3 + 0.8 * sqrt(-2 * ln(greatest(t.r_stay1, 1e-9))) * cos(2 * pi() * t.r_stay2))
                         * CASE t.vt WHEN 'MOTORCYCLE' THEN 0.7 WHEN 'TRUCK' THEN 1.4 ELSE 1 END
                     )::int))
           END AS stay,
           ((t.day + make_interval(hours => t.h, mins => floor(t.r_min * 60)::int,
                                   secs => floor(t.r_sec * 60)::int))
               AT TIME ZONE 'America/Argentina/Buenos_Aires') AS entry_ts
    FROM typed t
),
final AS (
    SELECT gen_random_uuid() AS id, x.vt, x.entry_ts, x.stay, x.r_pool, x.r_cancel,
           x.entry_ts + make_interval(mins => x.stay) AS exit_ts,
           row_number() OVER (ORDER BY x.entry_ts) AS rn
    FROM timed x
    WHERE x.entry_ts <= now()
),
shaped AS (
    SELECT f.*,
           CASE WHEN f.r_cancel < 0.02 THEN 'CANCELLED'
                WHEN f.exit_ts > now() THEN 'ACTIVE'
                ELSE 'COMPLETED' END AS status
    FROM final f
),
ins AS (
    INSERT INTO parking_session (id, license_plate, vehicle_type, entry_time, exit_time, amount_charged, status)
    SELECT s.id,
           pg_temp.demo_plate(
               CASE WHEN s.status = 'ACTIVE' THEN 100000 + s.rn::int ELSE floor(s.r_pool * 400)::int END,
               s.vt),
           s.vt,
           s.entry_ts,
           CASE WHEN s.status = 'COMPLETED' THEN s.exit_ts END,
           CASE WHEN s.status = 'COMPLETED' THEN round(pg_temp.demo_fee(s.stay, dr.rate), 2) END,
           s.status
    FROM shaped s
    JOIN demo_rates dr ON dr.vehicle_type = s.vt
    ORDER BY s.entry_ts
    ON CONFLICT DO NOTHING
    RETURNING id
)
INSERT INTO demo_session_ids SELECT id FROM ins;

WITH extra AS (
    SELECT g, random() AS r_type, random() AS r_min
    FROM generate_series(1, :active_now) AS g
),
typed AS (
    SELECT e.*,
           CASE WHEN r_type < 0.58 THEN 'CAR'
                WHEN r_type < 0.75 THEN 'MOTORCYCLE'
                WHEN r_type < 0.87 THEN 'PICKUP'
                WHEN r_type < 0.95 THEN 'VAN'
                ELSE 'TRUCK' END AS vt
    FROM extra e
),
ins AS (
    INSERT INTO parking_session (id, license_plate, vehicle_type, entry_time, exit_time, amount_charged, status)
    SELECT gen_random_uuid(),
           pg_temp.demo_plate(200000 + t.g, t.vt),
           t.vt,
           now() - make_interval(mins => 5 + floor(t.r_min * 230)::int),
           NULL::timestamptz,
           NULL::numeric,
           'ACTIVE'
    FROM typed t
    ON CONFLICT DO NOTHING
    RETURNING id
)
INSERT INTO demo_session_ids SELECT id FROM ins;

COMMIT;

SELECT s.status, count(*) AS sesiones, COALESCE(sum(s.amount_charged), 0) AS ganancia
FROM parking_session s
WHERE s.id IN (SELECT id FROM demo_session_ids)
GROUP BY s.status
ORDER BY s.status;
