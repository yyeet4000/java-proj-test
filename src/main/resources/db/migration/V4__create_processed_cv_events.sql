CREATE TABLE processed_cv_events (
    candidate_id TEXT NOT NULL,
    parsed_at TIMESTAMPTZ NOT NULL,
    event_id UUID NOT NULL,
    processed_at TIMESTAMPTZ NOT NULL,

    CONSTRAINT pk_processed_cv_events PRIMARY KEY (candidate_id, parsed_at)
);

CREATE INDEX ix_processed_cv_events_event_id ON processed_cv_events (event_id);
CREATE INDEX ix_processed_cv_events_processed_at ON processed_cv_events (processed_at);
