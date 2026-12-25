-- 다른 모듈 테이블(advertisement, publisher, ad_placement, creative)을 참조하는 FK는 뺐다
create table ad_selection (
    ad_selection_id UUID primary key,
    advertisement_id bigint not null,
    publisher_id bigint not null,
    placement_id bigint not null,
    advertisement_type varchar(10) not null,
    impression_price numeric(19, 2) not null,
    conversion_price numeric(19, 2) not null,
    expected_conversions_per_thousand_impressions numeric(19, 8) not null,
    expected_ecpm numeric(19, 2) not null,
    selected_at timestamptz not null,
    expires_at timestamptz not null,
    landing_url text not null,
    visitor_id UUID,
    creative_id bigint
);

create index idx_ad_selection_visitor_id_selected_at
    on ad_selection(visitor_id, selected_at);
