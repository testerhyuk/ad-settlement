-- ad_placement
-- 광고 지면 형식·크기 추가 (지면에 맞는 광고만 고르기 위해)
-- - 형식은 BANNER만 지원, 크기는 IAB 표준 4개
-- - 기존 지면은 가장 흔한 300x250(MEDIUM_RECTANGLE)으로 채운다
alter table ad_placement
    add column format varchar(20) not null default 'BANNER',
    add column size varchar(30) not null default 'MEDIUM_RECTANGLE',
    add column updated_at timestamptz null,
    add constraint ck_ad_placement_format
        check (format in ('BANNER')),
    add constraint ck_ad_placement_size
        check (size in ('MEDIUM_RECTANGLE', 'WIDE_SKYSCRAPER', 'MOBILE_BANNER', 'LEADERBOARD'));

alter table ad_placement
    alter column format drop default,
    alter column size drop default;