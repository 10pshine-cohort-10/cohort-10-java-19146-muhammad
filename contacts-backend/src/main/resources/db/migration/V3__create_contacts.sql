CREATE TABLE contacts (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id    BIGINT      NOT NULL REFERENCES users (id),
    first_name VARCHAR(50) NOT NULL,
    last_name  VARCHAR(50) NOT NULL,
    title      VARCHAR(100),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE TABLE contact_emails (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    contact_id BIGINT       NOT NULL REFERENCES contacts (id) ON DELETE CASCADE,
    label      VARCHAR(30)  NOT NULL,
    email      VARCHAR(254) NOT NULL
);

CREATE TABLE contact_phones (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    contact_id BIGINT      NOT NULL REFERENCES contacts (id) ON DELETE CASCADE,
    label      VARCHAR(30) NOT NULL,
    phone      VARCHAR(20) NOT NULL
);

-- postgres does not index foreign keys by itself
CREATE INDEX idx_contacts_user_id ON contacts (user_id);
CREATE INDEX idx_contact_emails_contact_id ON contact_emails (contact_id);
CREATE INDEX idx_contact_phones_contact_id ON contact_phones (contact_id);
