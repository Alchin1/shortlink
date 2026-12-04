-- Optional password protection for short links (BCrypt hash; null = public link).
alter table short_links add column password_hash varchar(100);
