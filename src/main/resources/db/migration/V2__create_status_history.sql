CREATE TABLE candidate_status_history (
    id UUID PRIMARY KEY,
    candidate_id TEXT NOT NULL,
    from_status VARCHAR(20) NOT NULL,
    to_status VARCHAR(20) NOT NULL,
    comment TEXT,
    changed_at TIMESTAMPTZ NOT NULL,

    CONSTRAINT fk_status_history_candidate
        FOREIGN KEY (candidate_id)
        REFERENCES candidates (id)
        ON DELETE CASCADE,
    CONSTRAINT chk_status_history_from_status
        CHECK (from_status IN ('NEW', 'IN_REVIEW', 'INVITED', 'APPROVED', 'REJECTED')),
    CONSTRAINT chk_status_history_to_status
        CHECK (to_status IN ('NEW', 'IN_REVIEW', 'INVITED', 'APPROVED', 'REJECTED'))
);

CREATE INDEX ix_status_history_candidate_changed
    ON candidate_status_history (candidate_id, changed_at DESC, id DESC);
