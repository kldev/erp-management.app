-- Reports that are built on demand: which there are, who built them and when, and what came out.
create table app.reports (
    code  text primary key,
    title text not null
);

create table app.report_runs (
    id           bigint primary key generated always as identity,
    report       text        not null references app.reports,
    params       jsonb       not null,
    requested_by uuid        not null references app.accounts,
    -- Not now(): both would be the start of the transaction.
    started_at   timestamptz not null default clock_timestamp(),
    finished_at  timestamptz,
    status       text        not null check (status in ('running', 'done', 'failed', 'busy')),
    row_count    integer,
    error        text,
    constraint ck_report_run_finished check ((finished_at is null) = (status = 'running'))
);
create index ix_report_run_report on app.report_runs (report, id desc);

-- The last built report. Names and values are those of that moment, so they do not change until the next one.
create table app.idle_stock_report (
    -- Without a foreign key: products are never deleted, and checking each row makes the build a third longer.
    product_id    uuid primary key,
    sku           text           not null,
    name          text           not null,
    active        boolean        not null,
    category_name text           not null,
    quantity      integer        not null,
    value         numeric(18, 2) not null,
    last_sold_on  date,
    idle_days     integer        not null
);

insert into app.reports (code, title)
values ('idle-stock', 'Idle stock');
