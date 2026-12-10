-- cpa_reservation
-- 환불 배치의 대상 조회용 인덱스
-- - 조회 조건: status = 'RESERVED' AND expires_at < :requestTime
create index idx_cpa_reservation_status_expires_at
    on cpa_reservation(status, expires_at);
