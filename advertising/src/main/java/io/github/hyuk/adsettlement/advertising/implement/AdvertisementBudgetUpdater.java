package io.github.hyuk.adsettlement.advertising.implement;

import io.github.hyuk.adsettlement.advertising.exception.AdvertisementNotFoundException;
import io.github.hyuk.adsettlement.advertising.persistence.AdvertisementRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
@RequiredArgsConstructor
public class AdvertisementBudgetUpdater {
    private final AdvertisementRepository advertisementRepository;

    public int deduct(Long advertisementId, BigDecimal deductionAmount) {
        return advertisementRepository.deductBudget(advertisementId, deductionAmount);
    }

    /**
     * 광고 예산 복구 (CPA 선차감 예약 환불)
     * - 복구 금액은 양수만 허용한다. 0 이하는 호출 쪽 버그이므로 바로 실패시킨다
     * - 갱신된 행이 1이 아니면 예외를 던져 호출한 쪽 트랜잭션 전체를 롤백시킨다
     */
    public void restore(Long advertisementId, BigDecimal restoreAmount) {
        if (restoreAmount == null || restoreAmount.signum() <= 0) {
            throw new IllegalArgumentException(
                    "복구 금액은 0보다 커야 합니다. advertisementId=" + advertisementId + ", restoreAmount=" + restoreAmount
            );
        }

        int restored = advertisementRepository.restoreBudget(advertisementId, restoreAmount);

        if (restored != 1) {
            throw new AdvertisementNotFoundException("해당 광고가 존재하지 않습니다. advertisementId=" + advertisementId);
        }
    }
}
