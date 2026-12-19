\set ON_ERROR_STOP on

BEGIN;

DO $$
BEGIN
    IF to_regclass('public.demo_session_ids') IS NULL THEN
        RAISE NOTICE 'No hay datos de demostración cargados.';
    ELSE
        EXECUTE 'DELETE FROM parking_session WHERE id IN (SELECT id FROM demo_session_ids)';
        EXECUTE 'DROP TABLE demo_session_ids';
    END IF;
END $$;

SELECT setval('parking_ticket_seq', COALESCE((SELECT MAX(ticket_number) FROM parking_session), 0) + 1, false);

COMMIT;
