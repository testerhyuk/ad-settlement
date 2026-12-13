-- publisher
-- 퍼블리셔 상태 추가 (광고 요청 검증에서 VERIFIED만 통과)
-- - PENDING: 소유 확인 대기, VERIFIED: 확인 완료, SUSPENDED: 정지
-- - 기존 퍼블리셔는 지금까지 광고를 받던 데이터라 VERIFIED로 채운다
alter table publisher
    add column status varchar(20) not null default 'VERIFIED',
    add constraint ck_publisher_status
        check (status in ('PENDING', 'VERIFIED', 'SUSPENDED')),
    add column updated_at timestamptz null;

-- 기본값이 남아 있으면 이후 등록도 VERIFIED가 되므로 지운다
-- 새 퍼블리셔의 상태는 코드에서 PENDING으로 넣는다
alter table publisher alter column status drop default;