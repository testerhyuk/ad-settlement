package io.github.hyuk.adsettlement.billing.persistence.enums;

public enum ReservationStatus {
    /**
     * 예약됨
     * - 노출 발생 시 전환 단가 1회분을 선차감한 상태
     * - 아직 전환이 발생하지 않았고, 예약 만료 시각(expires_at) 전이다
     * - 예산은 이미 차감되어 있으므로, 이 상태에서 전환이 오면 예산 차감 없이 CPA 과금만 확정한다
     */
    RESERVED,

    /**
     * 확정됨
     * - 예약 만료 전에 전환이 발생하여 선차감 금액이 실제 CPA 과금으로 확정된 상태
     * - 이후 같은 노출에서 추가 전환(PURCHASE 2~5회차)이 오면 선차감분이 없으므로 예산을 새로 차감한다
     */
    CONFIRMED,

    /**
     * 환불됨
     * - 예약 만료 시각까지 전환이 발생하지 않아 환불 배치가 선차감 금액을 광고 예산에 되돌린 상태
     * - 이후 전환 인정 기간(클릭 후 7일) 안에 전환이 오면 예산을 다시 차감하고 CPA 과금한 뒤 CONFIRMED로 바뀐다
     */
    REFUNDED
}
