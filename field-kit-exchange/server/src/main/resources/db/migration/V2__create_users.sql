CREATE TABLE users (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    email VARCHAR(255) NOT NULL,
    display_name VARCHAR(50) NOT NULL,
    role VARCHAR(20) NOT NULL DEFAULT 'USER',
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    reminder_emails_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT users_display_name_length
        CHECK (char_length(display_name) BETWEEN 2 AND 50),

    CONSTRAINT users_role_valid
        CHECK (role IN ('USER', 'ADMIN')),

    CONSTRAINT users_status_valid
        CHECK (status IN ('ACTIVE', 'SUSPENDED'))
);

CREATE UNIQUE INDEX users_email_unique_ignore_case
    ON users (lower(email));
