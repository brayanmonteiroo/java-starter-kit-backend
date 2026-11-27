CREATE TABLE activity_feed (
    id              BIGSERIAL PRIMARY KEY,
    event_type      VARCHAR(100) NOT NULL,
    title           VARCHAR(255) NOT NULL,
    body            VARCHAR(512) NULL,
    actor_email     VARCHAR(255) NULL,
    occurred_at     TIMESTAMPTZ NOT NULL,
    read_at         TIMESTAMPTZ NULL,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_activity_feed_occurred_at ON activity_feed(occurred_at DESC);
CREATE INDEX idx_activity_feed_unread ON activity_feed(read_at) WHERE read_at IS NULL;

CREATE TABLE bulk_jobs (
    id              BIGSERIAL PRIMARY KEY,
    type            VARCHAR(50) NOT NULL,
    status          VARCHAR(30) NOT NULL,
    total           INT NOT NULL DEFAULT 0,
    processed       INT NOT NULL DEFAULT 0,
    failed          INT NOT NULL DEFAULT 0,
    requested_by    BIGINT NULL REFERENCES users(id) ON DELETE SET NULL,
    payload_json    JSONB NOT NULL,
    error_summary   TEXT NULL,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    finished_at     TIMESTAMPTZ NULL
);

CREATE INDEX idx_bulk_jobs_created_at ON bulk_jobs(created_at DESC);
CREATE INDEX idx_bulk_jobs_status ON bulk_jobs(status);
