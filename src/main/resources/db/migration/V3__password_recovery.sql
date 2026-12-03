CREATE TABLE password_reset_requests (
    token_hash VARCHAR(64) NOT NULL PRIMARY KEY,
    user_id BIGINT NOT NULL,
    created_at BIGINT NOT NULL,
    expires_at BIGINT NOT NULL,
    used_at BIGINT,
    CONSTRAINT fk_reset_user FOREIGN KEY (user_id) REFERENCES users(id)
);
CREATE INDEX ix_reset_user ON password_reset_requests(user_id, expires_at);
