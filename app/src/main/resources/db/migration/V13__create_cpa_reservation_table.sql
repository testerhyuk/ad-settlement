create table cpa_reservation(
    reservation_id UUID primary key,
    advertiser_id bigint not null references advertiser(advertiser_id),
    impression_id UUID not null unique references ad_impression(impression_id),
    reservation_amount numeric(19, 3) not null,
    status varchar(20) not null check(status in ('RESERVED', 'CONFIRMED', 'REFUNDED')),
    created_at timestamptz not null,
    expires_at timestamptz not null,
    updated_at timestamptz null,

    check(reservation_amount > 0)
)