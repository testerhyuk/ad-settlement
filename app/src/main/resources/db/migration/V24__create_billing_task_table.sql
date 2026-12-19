create table billing_task(
    task_id UUID primary key,
    billing_type varchar(10) not null check (billing_type in ('CPM', 'CPA')),
    impression_id UUID not null references ad_impression(impression_id),
    conversion_id UUID references ad_conversion(conversion_id),
    advertisement_id bigint references advertisement(advertisement_id),
    status varchar(20) not null check ( status in ('PENDING', 'COMPLETED', 'FAILED') ),
    attempt_count int not null,
    last_error varchar(1000),
    created_at timestamptz not null,
    updated_at timestamptz,

    check (
        (billing_type = 'CPM'
            and conversion_id is null
        )
        or
        (billing_type = 'CPA'
            and conversion_id is not null
        )
    )
);

create unique index uk_billing_task_impression
    on billing_task(impression_id)
    where billing_type = 'CPM';

create unique index uk_billing_task_conversion
    on billing_task(conversion_id)
    where billing_type = 'CPA';

create index idx_billing_task_pending_created_at
    on billing_task(created_at)
    where status = 'PENDING';