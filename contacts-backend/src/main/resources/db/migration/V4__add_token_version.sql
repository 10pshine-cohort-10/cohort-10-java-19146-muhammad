-- goes up on every password change, login tokens with an older version stop working
ALTER TABLE users ADD COLUMN token_version INTEGER NOT NULL DEFAULT 0;
