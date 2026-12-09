-- cpa_reservation
-- 예약 시점의 광고 ID와 광고 타입을 스냅샷으로 저장한다
-- - 환불 배치, 전환 과금에서 ad_impression -> ad_selection을 거치지 않고 바로 사용
alter table cpa_reservation
    add column advertisement_id bigint not null references advertisement(advertisement_id),
    add column advertisement_type varchar(10) not null
        check(advertisement_type in ('PURCHASE', 'SIGN_UP', 'LEAD'));

-- billing
-- 과금이 어느 광고의 예산에서 차감됐는지 저장한다
-- - 과금 취소 및 조정 시 예산 복구 대상, 광고별 과금 집계 및 정합성 검증에 사용
alter table billing
    add column advertisement_id bigint not null references advertisement(advertisement_id);
