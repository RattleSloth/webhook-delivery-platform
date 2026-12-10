
-- 1. Registered consumer endpoints
CREATE TABLE webhook_endpoints (
    id UUID PRIMARY KEY,
    name VARCHAR(150) NOT NULL,
    target_url VARCHAR(2048) NOT NULL,
    signing_secret_encrypted TEXT,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 2. Incoming events
CREATE TABLE webhook_events (
    id UUID PRIMARY KEY,
    producer_id UUID NOT NULL,
    event_type VARCHAR(100) NOT NULL,
    payload JSONB NOT NULL,
    idempotency_key VARCHAR(255),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT uq_event_producer_idempotency
        UNIQUE (producer_id, idempotency_key)
);

-- 3. Event subscriptions
CREATE TABLE event_subscriptions (
    id UUID PRIMARY KEY,
    endpoint_id UUID NOT NULL,
    event_type VARCHAR(100) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_subscription_endpoint
        FOREIGN KEY (endpoint_id)
        REFERENCES webhook_endpoints(id),

    CONSTRAINT uq_endpoint_event_type
        UNIQUE (endpoint_id, event_type)
);

-- 4. Individual delivery jobs
CREATE TABLE webhook_deliveries (
    id UUID PRIMARY KEY,
    event_id UUID NOT NULL,
    endpoint_id UUID NOT NULL,

    status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    attempt_count INTEGER NOT NULL DEFAULT 0,

    next_attempt_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    last_attempt_at TIMESTAMPTZ,

    locked_at TIMESTAMPTZ,
    locked_by VARCHAR(100),

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_delivery_event
        FOREIGN KEY (event_id)
        REFERENCES webhook_events(id),

    CONSTRAINT fk_delivery_endpoint
        FOREIGN KEY (endpoint_id)
        REFERENCES webhook_endpoints(id),

    CONSTRAINT uq_event_endpoint
        UNIQUE (event_id, endpoint_id),

    CONSTRAINT chk_delivery_status
        CHECK (status IN (
            'PENDING',
            'IN_PROGRESS',
            'RETRY_SCHEDULED',
            'SUCCESS',
            'DEAD'
        )),

    CONSTRAINT chk_delivery_attempt_count
        CHECK (attempt_count >= 0)
);

-- 5. Individual HTTP delivery attempts
CREATE TABLE delivery_attempts (
    id UUID PRIMARY KEY,
    delivery_id UUID NOT NULL,

    attempt_number INTEGER NOT NULL,
    outcome VARCHAR(20) NOT NULL,

    response_status INTEGER,
    response_body TEXT,
    error_message TEXT,

    duration_ms BIGINT,
    attempted_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_attempt_delivery
        FOREIGN KEY (delivery_id)
        REFERENCES webhook_deliveries(id),

    CONSTRAINT uq_delivery_attempt_number
        UNIQUE (delivery_id, attempt_number),

    CONSTRAINT chk_attempt_number
        CHECK (attempt_number > 0),

    CONSTRAINT chk_attempt_outcome
        CHECK (outcome IN ('SUCCESS', 'FAILURE')),

    CONSTRAINT chk_response_status
        CHECK (
            response_status IS NULL
            OR response_status BETWEEN 100 AND 599
        ),

    CONSTRAINT chk_duration
        CHECK (duration_ms IS NULL OR duration_ms >= 0)
);

-- Indexes for common application queries

CREATE INDEX idx_subscription_event_type
    ON event_subscriptions(event_type, endpoint_id);

CREATE INDEX idx_delivery_endpoint
    ON webhook_deliveries(endpoint_id, created_at);

CREATE INDEX idx_delivery_ready
    ON webhook_deliveries(next_attempt_at, created_at)
    WHERE status IN ('PENDING', 'RETRY_SCHEDULED');

CREATE INDEX idx_attempt_delivery
    ON delivery_attempts(delivery_id, attempt_number);
