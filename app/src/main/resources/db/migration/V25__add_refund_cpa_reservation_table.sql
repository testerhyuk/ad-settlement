alter table cpa_reservation
add column refund_failed_at timestamptz,
add column refund_attempt_count int not null default 0;