create table ad_click(
    click_id UUID primary key,
    impression_id UUID not null references ad_impression(impression_id),
    received_at timestamptz not null,
    idempotency_key UUID not null unique
);