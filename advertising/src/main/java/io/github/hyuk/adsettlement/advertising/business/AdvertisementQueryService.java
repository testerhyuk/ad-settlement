package io.github.hyuk.adsettlement.advertising.business;

import io.github.hyuk.adsettlement.advertising.business.model.AdvertisementCandidate;
import io.github.hyuk.adsettlement.advertising.business.properties.PurchaseConversionLimitProperties;
import io.github.hyuk.adsettlement.advertising.exception.AdvertisementNotFoundException;
import io.github.hyuk.adsettlement.advertising.persistence.AdvertisementRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdvertisementQueryService {
    private final AdvertisementRepository advertisementRepository;
    private final PurchaseConversionLimitProperties purchaseConversionLimitProperties;

    public List<AdvertisementCandidate> findCandidates() {
        return advertisementRepository
                .findCandidates(Instant.now(), purchaseConversionLimitProperties.purchaseMaxBillingCount())
                .stream()
                .map(AdvertisementCandidate::from)
                .toList();
    }

    public Long getAdvertiserIdByAdvertisementId(Long advertisementId) {
        return advertisementRepository.findById(advertisementId)
                .orElseThrow(() -> new AdvertisementNotFoundException("해당 광고가 존재하지 않습니다."))
                .getAdvertiser().getAdvertiserId();
    }

    @Transactional
    public int deduct(Long advertisementId, BigDecimal deductionAmount) {
        return advertisementRepository.deductBudget(advertisementId, deductionAmount);
    }

    /**
     * 광고 예산 복구 (CPA 선차감 예약 환불)
     * - 호출한 쪽의 트랜잭션(환불 배치의 chunk 트랜잭션)에 참여한다
     * - 복구 금액은 양수만 허용한다. 0 이하는 호출 쪽 버그이므로 바로 실패시킨다
     * - 갱신된 행이 1이 아니면 예외를 던져 트랜잭션 전체(예약 상태 변경 포함)를 롤백시킨다
     */
    @Transactional
    public void restore(Long advertisementId, BigDecimal restoreAmount) {
        if (restoreAmount == null || restoreAmount.signum() <= 0) {
            throw new IllegalArgumentException("복구 금액은 0보다 커야 합니다.");
        }

        int restored = advertisementRepository.restoreBudget(advertisementId, restoreAmount);

        if (restored != 1) throw new AdvertisementNotFoundException("해당 광고가 존재하지 않습니다.");
    }
}