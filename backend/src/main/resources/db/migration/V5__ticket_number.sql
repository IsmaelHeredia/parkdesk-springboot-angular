CREATE SEQUENCE parking_ticket_seq START WITH 1 INCREMENT BY 1;

ALTER TABLE parking_session ADD COLUMN ticket_number BIGINT;

WITH numbered AS (
    SELECT id, ROW_NUMBER() OVER (ORDER BY entry_time, id) AS n FROM parking_session
)
UPDATE parking_session s SET ticket_number = numbered.n FROM numbered WHERE s.id = numbered.id;

SELECT setval('parking_ticket_seq', COALESCE((SELECT MAX(ticket_number) FROM parking_session), 0) + 1, false);

ALTER TABLE parking_session ALTER COLUMN ticket_number SET DEFAULT nextval('parking_ticket_seq');
ALTER TABLE parking_session ALTER COLUMN ticket_number SET NOT NULL;
CREATE UNIQUE INDEX uq_parking_session_ticket_number ON parking_session (ticket_number);
