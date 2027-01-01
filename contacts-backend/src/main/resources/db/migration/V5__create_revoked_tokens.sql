-- login tokens that were logged out before they expired
CREATE TABLE revoked_tokens (
	id VARCHAR(36) PRIMARY KEY,
	expires_at TIMESTAMP WITH TIME ZONE NOT NULL
);
