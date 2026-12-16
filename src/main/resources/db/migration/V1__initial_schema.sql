create table users
(
    id            uuid primary key,
    email         varchar(320) not null unique,
    display_name  varchar(100) not null,
    password_hash varchar(200) not null,
    created_at    timestamptz  not null
);

create table workspaces
(
    id         uuid primary key,
    name       varchar(100) not null,
    created_at timestamptz  not null
);

create table workspace_members
(
    id           uuid primary key,
    workspace_id uuid        not null references workspaces (id) on delete cascade,
    user_id      uuid        not null references users (id) on delete cascade,
    role         varchar(20) not null check (role in ('VIEWER', 'MEMBER', 'ADMIN', 'OWNER')),
    joined_at    timestamptz not null,
    unique (workspace_id, user_id)
);
create index workspace_members_user_idx on workspace_members (user_id);

create table boards
(
    id           uuid primary key,
    workspace_id uuid         not null references workspaces (id) on delete cascade,
    name         varchar(100) not null,
    created_at   timestamptz  not null
);
create index boards_workspace_idx on boards (workspace_id);

create table board_columns
(
    id       uuid primary key,
    board_id uuid         not null references boards (id) on delete cascade,
    name     varchar(100) not null,
    position bigint       not null
);
create index board_columns_board_idx on board_columns (board_id, position);

create table cards
(
    id          uuid primary key,
    board_id    uuid         not null references boards (id) on delete cascade,
    column_id   uuid         not null references board_columns (id) on delete cascade,
    title       varchar(200) not null,
    description text,
    position    bigint       not null,
    assignee_id uuid         references users (id) on delete set null,
    version     bigint       not null,
    created_at  timestamptz  not null,
    updated_at  timestamptz  not null
);
create index cards_column_idx on cards (column_id, position);
create index cards_board_idx on cards (board_id);

create table activity_events
(
    id         uuid primary key,
    board_id   uuid        not null references boards (id) on delete cascade,
    actor_id   uuid        references users (id) on delete set null,
    type       varchar(40) not null,
    payload    jsonb       not null default '{}',
    created_at timestamptz not null
);
create index activity_events_board_idx on activity_events (board_id, created_at desc);
