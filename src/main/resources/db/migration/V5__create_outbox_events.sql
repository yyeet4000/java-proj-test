CREATE TABLE outbox_events (
    id UUID PRIMARY KEY,
    aggregate_id TEXT NOT NULL,
    event_key TEXT NOT NULL,
    event_type VARCHAR(100) NOT NULL,
    topic TEXT NOT NULL,
    payload JSONB NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    attempts INTEGER NOT NULL DEFAULT 0,
    next_attempt_at TIMESTAMPTZ NOT NULL,
    locked_at TIMESTAMPTZ,
    claim_token UUID,
    published_at TIMESTAMPTZ,
    dead_at TIMESTAMPTZ,
    last_error TEXT,
    created_at TIMESTAMPTZ NOT NULL,

    CONSTRAINT chk_outbox_status
        CHECK (status IN ('PENDING', 'PROCESSING', 'PUBLISHED', 'DEAD')),
    CONSTRAINT chk_outbox_attempts
        CHECK (attempts >= 0),
    CONSTRAINT chk_outbox_claim
        CHECK (
            (status = 'PROCESSING' AND locked_at IS NOT NULL AND claim_token IS NOT NULL)
            OR
            (status <> 'PROCESSING' AND locked_at IS NULL AND claim_token IS NULL)
        )
);

CREATE INDEX ix_outbox_ready
    ON outbox_events (next_attempt_at, created_at)
    WHERE status = 'PENDING';

CREATE INDEX ix_outbox_stale
    ON outbox_events (locked_at, created_at)
    WHERE status = 'PROCESSING';

CREATE INDEX ix_outbox_published_cleanup
    ON outbox_events (published_at, id)
    WHERE status = 'PUBLISHED';

CREATE INDEX ix_outbox_dead
    ON outbox_events (dead_at, id)
    WHERE status = 'DEAD';

CREATE INDEX ix_outbox_aggregate
    ON outbox_events (aggregate_id, created_at);
