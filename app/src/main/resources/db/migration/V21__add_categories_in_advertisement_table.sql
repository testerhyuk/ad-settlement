-- advertisement
-- 광고 카테고리 추가 (퍼블리셔 차단 카테고리와 맞춰 민감한 광고를 거르기 위해)
-- - 퍼블리셔 blocked_categories와 같은 민감 카테고리 10개 중 0개 이상
-- - 일반 광고(패션, 여행 등)는 해당 카테고리가 없으므로 빈 배열이다
-- - 기존·신규 광고 모두 빈 배열이 의미 있는 기본값이라 기본값을 남겨 둔다
-- - 카테고리를 추가하거나 바꾸면 AdvertisementCategory enum과 이 CHECK 제약을 함께 바꾼다
alter table advertisement
    add column categories text[] not null default '{}',
    add constraint ck_advertisement_categories_values
        check (categories <@ array[
            'GAMBLING', 'ADULT', 'ALCOHOL', 'TOBACCO', 'DATING',
            'POLITICS', 'RELIGION', 'GET_RICH_QUICK', 'WEIGHT_LOSS', 'COSMETIC_PROCEDURES'
        ]::text[]);
