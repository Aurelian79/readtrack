ALTER TABLE reading_sessions
    ADD COLUMN active_seconds BIGINT NOT NULL DEFAULT 0;

ALTER TABLE reading_sessions
    ADD COLUMN current_page INTEGER;

ALTER TABLE reading_sessions
    ADD COLUMN last_event_at TIMESTAMP;

ALTER TABLE reading_sessions
    ADD COLUMN status VARCHAR(20) NOT NULL DEFAULT 'COMPLETED';

CREATE INDEX idx_sessions_status ON reading_sessions(status);
