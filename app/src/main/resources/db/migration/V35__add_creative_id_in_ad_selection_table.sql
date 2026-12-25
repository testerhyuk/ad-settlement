-- 뽑힌 광고에서 실제로 나간 소재
-- 기존 선정 기록은 어떤 소재가 나갔는지 알 수 없어 null을 허용한다
alter table ad_selection
    add column creative_id bigint references creative(creative_id);
