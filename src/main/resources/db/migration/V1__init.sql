create table users (
  id            uuid primary key,
  email         varchar(255) not null unique,
  password_hash varchar(100) not null,
  full_name     varchar(120) not null,
  role          varchar(20)  not null,
  created_at    timestamptz  not null default now()
);

create table products (
  id          uuid primary key,
  sku         varchar(64)  not null unique,
  name        varchar(200) not null,
  description text,
  price       numeric(12,2) not null check (price >= 0),
  active      boolean not null default true,
  version     bigint  not null default 0,
  created_at  timestamptz not null default now()
);
create index idx_products_name_lower on products (lower(name));

create table inventory (
  product_id uuid primary key references products(id),
  quantity   int  not null check (quantity >= 0)   -- DB-level guard: stock can never go negative
);

create table cart_items (
  user_id    uuid not null references users(id) on delete cascade,
  product_id uuid not null references products(id),
  quantity   int  not null check (quantity > 0),
  primary key (user_id, product_id)
);

create table orders (
  id              uuid primary key,
  user_id         uuid not null references users(id),
  status          varchar(20)   not null,
  total           numeric(12,2) not null,
  idempotency_key varchar(100)  not null,
  created_at      timestamptz   not null default now(),
  updated_at      timestamptz   not null default now(),
  unique (user_id, idempotency_key)               -- idempotent checkout
);
create index idx_orders_user_created on orders (user_id, created_at desc);
create index idx_orders_status_created on orders (status, created_at);

create table order_items (
  id           uuid primary key,
  order_id     uuid not null references orders(id) on delete cascade,
  product_id   uuid not null references products(id),
  product_name varchar(200)  not null,             -- snapshot at purchase time
  unit_price   numeric(12,2) not null,             -- snapshot at purchase time
  quantity     int not null check (quantity > 0)
);
create index idx_order_items_order on order_items (order_id);

create table payments (
  id              uuid primary key,
  order_id        uuid not null references orders(id),
  amount          numeric(12,2) not null,
  status          varchar(20)  not null,
  provider_ref    varchar(100),
  idempotency_key varchar(100) not null,
  created_at      timestamptz  not null default now(),
  unique (order_id, idempotency_key)               -- idempotent payment
);
create index idx_payments_provider_ref on payments (provider_ref);
