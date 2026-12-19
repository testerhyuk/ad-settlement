-- advertisement
-- 상태에 SUSPENDED 추가 (과금이 계속 실패해 시스템이 정지한 광고)
-- - 광고주가 멈춘 PAUSED와 구분하기 위해 따로 둔다
-- - 기존 제약은 V3에서 이름 없이 만들어, PostgreSQL이 붙인 이름(advertisement_status_check)으로 지운다
alter table advertisement
    drop constraint advertisement_status_check,
    add constraint ck_advertisement_status
        check (status in ('ACTIVE', 'PAUSED', 'ENDED', 'SCHEDULED', 'SUSPENDED'));
