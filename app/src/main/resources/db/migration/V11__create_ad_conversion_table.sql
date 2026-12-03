create table ad_conversion(
    conversion_id UUID primary key,
    click_id UUID not null references ad_click(click_id),
    advertiser_id bigint not null references advertiser(advertiser_id),
    external_conversion_id varchar(100) not null,
    occurred_at timestamptz not null,
    received_at timestamptz not null,

    constraint uk_ad_conversion_advertiser_external_id
          unique (advertiser_id, external_conversion_id)
);

create index idx_ad_conversion_click_id
on ad_conversion(click_id);