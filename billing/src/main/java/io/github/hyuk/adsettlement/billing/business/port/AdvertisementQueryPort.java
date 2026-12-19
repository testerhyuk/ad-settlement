package io.github.hyuk.adsettlement.billing.business.port;

import java.math.BigDecimal;

public interface AdvertisementQueryPort {
    Long getAdvertiserId(Long advertisementId);

    int deduct(Long advertisementId, BigDecimal budgetAmount);

    // CPA 선차감 예약 환불 시 광고 예산 복구
    // - 금액 검증(양수)과 광고 존재 여부 확인은 구현체(advertising)에서 하며, 실패 시 예외를 던진다
    void restore(Long advertisementId, BigDecimal restoreAmount);

    // 과금 연속 실패 시 광고 중지
    void suspend(Long advertisementId);
}
