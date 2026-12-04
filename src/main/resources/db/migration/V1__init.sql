create table users (
    id            bigint generated always as identity primary key,
    email         varchar(254) not null,
    display_name  varchar(80)  not null,
    password_hash varchar(100) not null,
    created_at    timestamptz  not null default now(),
    constraint uq_users_email unique (email),
    constraint ck_users_email_lowercase check (email = lower(email))
);

create table short_links (
    id              bigint generated always as identity primary key,
    code            varchar(32)   not null,
    original_url    varchar(2048) not null,
    title           varchar(200),
    owner_id        bigint references users (id) on delete cascade,
    custom_alias    boolean       not null default false,
    active          boolean       not null default true,
    created_at      timestamptz   not null default now(),
    updated_at      timestamptz   not null default now(),
    expires_at      timestamptz,
    click_count     bigint        not null default 0,
    last_clicked_at timestamptz,
    constraint uq_short_links_code unique (code),
    constraint ck_short_links_code_format check (code ~ '^[A-Za-z0-9_-]{3,32}$'),
    constraint ck_short_links_url_scheme check (original_url ~* '^https?://'),
    constraint ck_short_links_click_count check (click_count >= 0)
);

-- Dashboard listing: a user's links, newest first.
create index ix_short_links_owner_created on short_links (owner_id, created_at desc) where owner_id is not null;

create table link_clicks (
    id            bigint generated always as identity primary key,
    link_id       bigint      not null references short_links (id) on delete cascade,
    clicked_at    timestamptz not null default now(),
    referrer_host varchar(255),
    browser       varchar(40),
    os            varchar(40),
    device        varchar(20),
    visitor_hash  varchar(16)
);

-- Analytics range scans per link.
create index ix_link_clicks_link_time on link_clicks (link_id, clicked_at);
