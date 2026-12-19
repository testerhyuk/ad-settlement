package io.github.hyuk.adsettlement.billing.persistence.enums;

public enum BillingTaskStatus {
    PENDING, // 과금 대기 (아직 과금 전이거나, 실패해서 재시도를 기다림)
    COMPLETED, // 과금 완료
    FAILED // 최대 횟수까지 실패해 재시도를 멈춤 (사람이 원인을 고친 뒤 PENDING으로 되돌림)
}
