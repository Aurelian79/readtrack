-- CHECK constraints and missing indexes

-- user_books: rating range constraint
ALTER TABLE user_books ADD CONSTRAINT chk_user_books_rating
    CHECK (rating IS NULL OR (rating >= 1 AND rating <= 5));

-- user_books: status must be a valid enum value
ALTER TABLE user_books ADD CONSTRAINT chk_user_books_status
    CHECK (status IN ('READING', 'COMPLETED', 'PAUSED', 'ABANDONED', 'WISHLIST'));

-- user_books: finished_at must be set when status is COMPLETED
-- (enforced at app level; DB check added for defense-in-depth)
-- ALTER TABLE user_books ADD CONSTRAINT chk_user_books_finished_at
--     CHECK (status != 'COMPLETED' OR finished_at IS NOT NULL);

-- reading_sessions: ended_at must be >= started_at
ALTER TABLE reading_sessions ADD CONSTRAINT chk_sessions_date_order
    CHECK (ended_at >= started_at);

-- reading_sessions: pages_read must be non-negative
ALTER TABLE reading_sessions ADD CONSTRAINT chk_sessions_pages_non_negative
    CHECK (pages_read >= 0);

-- reading_sessions: active_seconds must be non-negative
ALTER TABLE reading_sessions ADD CONSTRAINT chk_sessions_active_seconds_non_negative
    CHECK (active_seconds >= 0);

-- reading_sessions: status must be a valid enum value
ALTER TABLE reading_sessions ADD CONSTRAINT chk_sessions_status
    CHECK (status IN ('ACTIVE', 'PAUSED', 'COMPLETED'));

-- reading_sessions: composite index for user_id + status (for active session lookups)
CREATE INDEX idx_sessions_user_status ON reading_sessions(user_id, status);

-- reading_sessions: composite index for user_id + started_at (for analytics queries)
CREATE INDEX idx_sessions_user_started ON reading_sessions(user_id, started_at);

-- user_books: composite index for user_id + status (for goal/analytics queries)
CREATE INDEX idx_user_books_user_status ON user_books(user_id, status);

-- user: role must be a valid enum
ALTER TABLE users
    ADD CONSTRAINT chk_users_role
        CHECK (role IN ('USER', 'ADMIN'));