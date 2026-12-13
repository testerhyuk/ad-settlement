-- publisher
-- 퍼블리셔 차단 목록 추가 (광고 요청 검증 결과로 비딩에 넘겨 차단된 광고를 거르기 위해)
-- - blocked_categories: 차단할 민감 카테고리 (IAB 콘텐츠 분류의 민감 주제 기준 10개)
-- - blocked_domains: 차단할 광고주 도메인 (정규화된 호스트, 하위 도메인까지 차단)
-- - 기존·신규 퍼블리셔 모두 빈 배열(아무것도 차단하지 않음)로 시작하므로 기본값을 남겨 둔다
-- - 중복 값 제거와 도메인 형식 검사는 차단 목록 설정 API에서 한다
alter table publisher
    add column blocked_categories text[] not null default '{}',
    add column blocked_domains text[] not null default '{}',
    add constraint ck_publisher_blocked_domains_limit
        check (cardinality(blocked_domains) <= 500),
    add constraint ck_publisher_blocked_categories_values
        check (blocked_categories <@ array[
            'GAMBLING', 'ADULT', 'ALCOHOL', 'TOBACCO', 'DATING',
            'POLITICS', 'RELIGION', 'GET_RICH_QUICK', 'WEIGHT_LOSS', 'COSMETIC_PROCEDURES'
        ]::text[]);
