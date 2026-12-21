-- advertisement
-- 상태에 BANNED 추가 (약관 위반으로 관리자가 중지한 광고)
-- - 과금 실패로 시스템이 정지한 SUSPENDED와 구분하기 위해 따로 둔다
alter table advertisement
    drop constraint ck_advertisement_status,
    add constraint ck_advertisement_status
        check (status in ('ACTIVE', 'PAUSED', 'ENDED', 'SCHEDULED', 'SUSPENDED', 'BANNED'));

-- advertiser
-- 광고주 상태 추가 (약관을 위반한 광고주 차단)
-- - ACTIVE: 정상, BLOCKED: 차단
-- - 기존 광고주는 모두 ACTIVE로 채운다
alter table advertiser
    add column status varchar(20) not null default 'ACTIVE',
    add constraint ck_advertiser_status
        check (status in ('ACTIVE', 'BLOCKED'));

-- 새 광고주의 상태는 코드에서 ACTIVE로 넣는다
alter table advertiser alter column status drop default;
