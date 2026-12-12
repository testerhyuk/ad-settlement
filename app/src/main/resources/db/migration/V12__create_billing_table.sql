create table billing(
    billing_id UUID primary key,
    advertiser_id bigint not null references advertiser(advertiser_id),
    impression_id UUID not null references ad_impression(impression_id),
    conversion_id UUID null references ad_conversion(conversion_id),
    billing_type varchar(10) not null check (billing_type in ('CPM', 'CPA')),
    billing_amount numeric(19, 3) not null,
    created_at timestamptz not null,

    check (
        (billing_type = 'CPM'
            and conversion_id is null
        )
        or
        (billing_type = 'CPA'
            and conversion_id is not null
        )
    ),

    check ( billing_amount > 0 )
);

create unique index uk_billing_impression
on billing(impression_id)
where billing_type = 'CPM';

create unique index uk_billing_conversion
on billing(conversion_id)
where billing_type = 'CPA';