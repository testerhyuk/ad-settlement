create table ad_hide(
    hide_id UUID primary key,
    impression_id UUID references ad_impression(impression_id) not null,
    visitor_id UUID not null,
    advertiser_id bigint references advertiser(advertiser_id) not null,
    advertisement_id bigint references advertisement(advertisement_id) not null,
    reason varchar(20) not null,
    received_at timestamptz not null,

    constraint uk_ad_hide_impression_id unique (impression_id),

    check ( reason in ('NOT_INTERESTED', 'TOO_FREQUENT', 'INAPPROPRIATE') )
);

create index idx_ad_hide_visitor_id_received_at
    on ad_hide (visitor_id, received_at);