-- publisher
-- 퍼블리셔 주제 추가 (비딩에서 광고 주제와 맞는지 비교하기 위해)
-- - topics: 사이트 주제 1~2개 (blocked_categories와 별개, 차단이 아니라 랭킹에 쓴다)
-- - 기존 퍼블리셔는 주제를 알 수 없으므로 GENERAL(종합)로 채운다
alter table publisher
    add column topics text[] not null default '{GENERAL}',
    add constraint ck_publisher_topics_count
        check (cardinality(topics) between 1 and 2),
    add constraint ck_publisher_topics_values
        check (topics <@ array[
            'SPORTS', 'FASHION_BEAUTY', 'FOOD', 'TRAVEL', 'TECH', 'GAME', 'FINANCE',
            'EDUCATION', 'HEALTH', 'HOME_FAMILY', 'AUTO', 'ENTERTAINMENT', 'GENERAL'
        ]::text[]);

-- 기본값이 남아 있으면 주제를 고르지 않아도 GENERAL로 등록되므로 지운다
alter table publisher alter column topics drop default;
