-- Phase 1 baseline migration placeholder for payment_db.
-- Payment intents, ledger entries, idempotency keys, and outbox tables will be added in Phase 3.
CREATE TABLE IF NOT EXISTS service_schema_metadata (
    service_name VARCHAR(64) PRIMARY KEY,
    schema_version VARCHAR(32) NOT NULL,
    initialized_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

INSERT INTO service_schema_metadata (service_name, schema_version)
VALUES ('payment-service', 'V1')
ON CONFLICT (service_name) DO NOTHING;
