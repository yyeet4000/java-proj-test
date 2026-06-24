CREATE TABLE candidates (
    id TEXT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    email TEXT NOT NULL,
    phone VARCHAR(30),
    position TEXT NOT NULL,
    pos_label TEXT,
    city TEXT,
    telegram TEXT,
    total_exp TEXT,
    total_exp_months INTEGER NOT NULL DEFAULT 0,
    stack TEXT,
    education TEXT,
    verdict VARCHAR(20) NOT NULL,
    summary TEXT,
    criteria JSONB NOT NULL DEFAULT '[]'::jsonb,
    experience JSONB NOT NULL DEFAULT '[]'::jsonb,
    questions JSONB NOT NULL DEFAULT '[]'::jsonb,
    status VARCHAR(20) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    row_version BIGINT NOT NULL DEFAULT 0,

    CONSTRAINT chk_candidates_verdict
        CHECK (verdict IN ('FIT', 'PARTIAL', 'NO_FIT')),
    CONSTRAINT chk_candidates_status
        CHECK (status IN ('NEW', 'IN_REVIEW', 'INVITED', 'APPROVED', 'REJECTED')),
    CONSTRAINT chk_candidates_total_exp_months
        CHECK (total_exp_months >= 0)
);

CREATE UNIQUE INDEX uq_candidates_email_ci ON candidates (LOWER(email));
CREATE INDEX ix_candidates_verdict ON candidates (verdict);
CREATE INDEX ix_candidates_status ON candidates (status);
CREATE INDEX ix_candidates_position ON candidates (position);
CREATE INDEX ix_candidates_total_exp_months ON candidates (total_exp_months);
CREATE INDEX ix_candidates_created_at_id ON candidates (created_at DESC, id ASC);
