-- advertisement
-- 광고 주제 추가 (비딩에서 퍼블리셔 주제와 맞는지 비교하기 위해)
-- - topics: 광고 주제 1~2개, 값은 publisher.topics와 같다 (categories와 별개, 차단이 아니라 랭킹에 쓴다)
-- - 기존 광고는 주제를 알 수 없으므로 GENERAL(종합)로 채운다
alter table advertisement
    add column topics text[] not null default '{GENERAL}',
    add constraint ck_advertisement_topics_count
        check (cardinality(topics) between 1 and 2),
    add constraint ck_advertisement_topics_values
        check (topics <@ array[
            'SPORTS', 'FASHION_BEAUTY', 'FOOD', 'TRAVEL', 'TECH', 'GAME', 'FINANCE',
            'EDUCATION', 'HEALTH', 'HOME_FAMILY', 'AUTO', 'ENTERTAINMENT', 'GENERAL'
        ]::text[]);

-- 기본값이 남아 있으면 주제를 고르지 않아도 GENERAL로 등록되므로 지운다
alter table advertisement alter column topics drop default;

-- 평균 일일예산 추가 (예산을 하루에 얼마나 빨리 쓸지 정하는 값)
-- - 기존 광고는 광고주가 정한 값이 없으므로 남은 예산으로 채워 지금처럼 나가게 한다
-- - 남은 예산이 전환 단가보다 적으면 아래 제약에 걸리므로 전환 단가로 채운다
alter table advertisement add column average_daily_budget numeric(19, 0);

update advertisement
set average_daily_budget = greatest(ceil(budget_amount), conversion_price);

-- 전환 단가보다 작으면 전환 한 건만으로 하루 한도를 넘을 수 있다
alter table advertisement
    alter column average_daily_budget set not null,
    add constraint ck_advertisement_average_daily_budget
        check (average_daily_budget >= conversion_price);
