-- Incremented when a password changes; session tokens carry the version they were issued with,
-- so older tokens (other devices, stolen cookies) stop working immediately.
alter table users add column session_version integer not null default 0;
