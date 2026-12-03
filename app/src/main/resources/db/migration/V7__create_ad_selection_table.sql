create table ad_selection(
    ad_selection_id UUID primary key,
    advertisement_id bigint not null references advertisement(advertisement_id),
    publisher_id bigint not null references publisher(publisher_id),
    placement_id bigint not null references ad_placement(placement_id),
    advertisement_type varchar(10) not null check(advertisement_type in ('PURCHASE', 'SIGN_UP', 'LEAD')),
    impression_price numeric(19, 2) not null,
    conversion_price numeric(19, 2) not null,
    expected_conversions_per_thousand_impressions numeric(19, 8) not null,
    expected_ecpm numeric(19, 2) not null,
    selected_at timestamptz not null,
    expires_at timestamptz not null,
    landing_url text not null,

    constraint ck_ad_selection_valid_period check(selected_at < expires_at),
    constraint ck_ad_selection_prices check(impression_price > 0 and conversion_price > 0),
    constraint ck_ad_selection_expected_conversions check(expected_conversions_per_thousand_impressions >= 0),
    constraint ck_ad_selection_expected_ecpm check(expected_ecpm >= 0)
);