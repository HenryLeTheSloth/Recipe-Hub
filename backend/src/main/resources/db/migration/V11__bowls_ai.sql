create table bowls (
    id         bigint generated always as identity primary key,
    user_id    bigint      not null references users (id) on delete cascade,
    name       varchar(60) not null,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);
create index bowls_user_idx on bowls (user_id, updated_at desc);

-- unique DEFERRABLE: thay toàn bộ dòng khi lưu bát (chèn mới trước khi xóa cũ) và khi gộp nguyên liệu
create table bowl_items (
    id            bigint generated always as identity primary key,
    bowl_id       bigint         not null references bowls (id) on delete cascade,
    ingredient_id bigint         not null references ingredients (id) on delete restrict,
    quantity      numeric(10, 2) not null check (quantity > 0),
    unit          varchar(10)    not null,
    position      int            not null,
    created_at    timestamptz    not null default now(),
    updated_at    timestamptz    not null default now(),
    constraint ux_bowl_items unique (bowl_id, ingredient_id) deferrable initially deferred
);
create index bowl_items_ingredient_idx on bowl_items (ingredient_id);

create table ai_reviews (
    id                bigint generated always as identity primary key,
    bowl_id           bigint       not null references bowls (id) on delete cascade,
    user_id           bigint       not null references users (id) on delete cascade,
    model             varchar(100),
    score             int check (score between 0 and 100),
    summary           text,
    result            jsonb,
    prompt_tokens     int,
    completion_tokens int,
    status            varchar(10)  not null,
    created_at        timestamptz  not null default now(),
    updated_at        timestamptz  not null default now()
);
create index ai_reviews_bowl_idx on ai_reviews (bowl_id, created_at desc);
create index ai_reviews_user_idx on ai_reviews (user_id, created_at);
