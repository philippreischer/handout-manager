-- V11__add_project_invite_link.sql

ALTER TABLE project
    ADD COLUMN invite_token                VARCHAR(43),
    ADD COLUMN invite_token_expires_at     TIMESTAMP WITH TIME ZONE,

    ADD CONSTRAINT uq_project_invite_token UNIQUE (invite_token),
    ADD CONSTRAINT ck_project_invite_link CHECK
    ((invite_token IS NOT NULL) = (invite_token_expires_at IS NOT NULL));
