-- Single-use tokens sent by email (password reset, email verification). Only a SHA-256 hash is stored.
create table auth_tokens (
    id          bigint generated always as identity primary key,
    user_id     bigint      not null references users (id) on delete cascade,
    purpose     varchar(20) not null check (purpose in ('reset_password', 'verify_email')),
    token_hash  char(64)    not null unique,
    created_at  timestamptz not null,
    expires_at  timestamptz not null,
    used_at     timestamptz
);

create index auth_tokens_user_purpose_idx on auth_tokens (user_id, purpose, created_at desc);
