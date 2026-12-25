package io.github.hyuk.adsettlement.billing.business;

import io.github.hyuk.adsettlement.billing.business.model.*;
import io.github.hyuk.adsettlement.billing.business.port.AdImpressionQueryPort;
import io.github.hyuk.adsettlement.billing.business.port.AdSelectionQueryPort;
import io.github.hyuk.adsettlement.billing.business.port.AdvertisementQueryPort;
import io.github.hyuk.adsettlement.billing.business.properties.BillingProperties;
import io.github.hyuk.adsettlement.billing.exception.AdvertisementNotFoundException;
import io.github.hyuk.adsettlement.billing.implement.*;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class BillingService {
    private final AdImpressionQueryPort adImpressionQueryPort;
    private final AdSelectionQueryPort adSelectionQueryPort;
    private final AdvertisementQueryPort advertisementQueryPort;
    private final BillingAppender billingAppender;
    private final CpaReservationAppender cpaReservationAppender;
    private final BillingProperties billingProperties;
    private final CpaReservationReader cpaReservationReader;
    private final BillingReader billingReader;
    private final CpaReservationUpdater cpaReservationUpdater;
    private final BillingTaskUpdater billingTaskUpdater;

    @Transactional
    public void deductCpm(UUID impressionId) {
        // 노출 과금 내역 정보에서 과금 상태 확인 -> 이미 COMPLETED면 과금 안함
        if (!billingTaskUpdater.completeCpm(impressionId)) return;

        // 1. impressionId로 광고 노출 정보 조회
        // 2. 노출 정보 검증
        UUID adSelectionId = adImpressionQueryPort.getAdSelectionIdByImpressionId(impressionId);

        // 3. adSelectionId로 광고 선정 정보 조회
        // 4. 광고 선정 정보 검증
        // 5. 당시 impressionPrice, conversionPrice 추출
        AdSelectionInfo adSelectionInfo = adSelectionQueryPort.getAdSelection(adSelectionId);

        BigDecimal impressionPrice = adSelectionInfo.impressionPrice();
        BigDecimal conversionPrice = adSelectionInfo.conversionPrice();

        // 6. advertisementId로 광고 정보 조회
        // 7. 광고 정보 검증
        // 8. advertiserId 추출
        Long advertiserId = advertisementQueryPort.getAdvertiserId(adSelectionInfo.advertisementId());

        /*
            9. 과금액 및 예약 금액 계산
            - CPM = impressionPrice / 1000
            - CPA 예약 금액 = conversionPrice * 1,000회 노출당 예상 전환 수 * 안전 배수 / 1000 (소수 셋째 자리까지 올림)
            - 총 차감액 = CPM + CPA 예약 금액
        */
        BigDecimal cpm = impressionPrice.divide(BigDecimal.valueOf(1000), 3, RoundingMode.UNNECESSARY);
        BigDecimal reservationAmount = conversionPrice
                .multiply(adSelectionInfo.expectedConversionsPerThousandImpressions())
                .multiply(billingProperties.reservation().safetyMultiplier())
                .divide(BigDecimal.valueOf(1000), 3, RoundingMode.UP);
        BigDecimal totalDeduction = cpm.add(reservationAmount);

        // 10. CPM 과금 내역 저장
        //     - billing 테이블
        //     - billingType = CPM
        BillingInfo billingInfo = billingAppender.saveCPM(
                advertiserId,
                adSelectionInfo.advertisementId(),
                impressionId,
                cpm
        );

        // 11. CPA 예약 내역 저장
        //     - cpa_reservation 테이블
        //     - status = RESERVED
        //     - expiresAt = 현재 시각 + 1시간
        //     - 광고 ID, 광고 타입은 선정 시점 값을 스냅샷으로 저장
        Instant expiresAt = billingInfo.createdAt().plus(Duration.ofHours(billingProperties.reservation().expirationDuration()));

        cpaReservationAppender.saveCpaReservation(
                advertiserId,
                adSelectionInfo.advertisementId(),
                adSelectionInfo.advertisementType(),
                impressionId,
                reservationAmount,
                expiresAt,
                conversionPrice
        );

        // 12. 광고 예산 차감
        //     - budgetAmount -= (CPM + CPA 예약 금액)
        //     - 마이너스 허용
        int deducted = advertisementQueryPort.deduct(adSelectionInfo.advertisementId(), totalDeduction);

        if (deducted != 1) throw new AdvertisementNotFoundException("해당 광고가 존재하지 않습니다.");
    }

    @Transactional
    public void deductCpa(UUID impressionId, UUID conversionId) {
        // 전환 과금 내역 정보에서 과금 상태 확인 -> 이미 COMPLETED면 과금 안함
        if (!billingTaskUpdater.completeCpa(conversionId)) return;

        CpaReservationInfo cpaReservationInfo = cpaReservationReader.findByImpressionIdForUpdate(impressionId);

        deductCpaByReservationStatus(cpaReservationInfo, conversionId);
    }

    private void deductCpaByReservationStatus(CpaReservationInfo cpaReservationInfo, UUID conversionId) {
        if (cpaReservationInfo.reserved()) {
            confirmReserved(cpaReservationInfo);

        } else if (cpaReservationInfo.refunded()) {
            confirmRefunded(cpaReservationInfo);

        } else if (cpaReservationInfo.confirmed()) {
            // SIGN_UP, LEAD이거나 PURCHASE 최대 횟수에 도달했으면 과금하지 않는다
            if (!chargeAdditionalPurchase(cpaReservationInfo)) return;

        } else {
            throw new IllegalStateException(
                    "처리할 수 없는 예약 상태입니다."
                    + " reservationId: " + cpaReservationInfo.reservationId()
            );
        }

        billingAppender.saveCPA(
                cpaReservationInfo.advertiserId(),
                cpaReservationInfo.advertisementId(),
                cpaReservationInfo.impressionId(),
                conversionId,
                cpaReservationInfo.conversionPrice()
        );
    }

    // RESERVED: 나머지 차감 -> 확정
    private void confirmReserved(CpaReservationInfo cpaReservationInfo) {
        // 나머지 = 청구할 예산 - 노출 때 미리 뺀 예산
        BigDecimal remaining = cpaReservationInfo.conversionPrice()
                        .subtract(cpaReservationInfo.reservationAmount());

        // 전액을 미리 뺀 예약은 나머지가 0이므로 차감하지 않는다
        if (remaining.compareTo(BigDecimal.ZERO) > 0) {
            int deducted = advertisementQueryPort.deduct(
                    cpaReservationInfo.advertisementId(),
                    remaining
            );

            if (deducted != 1) throw new AdvertisementNotFoundException(
                    "해당 광고가 존재하지 않습니다. "
                    + "advertisementId: " + cpaReservationInfo.advertisementId()
                    + ", advertiserId: " + cpaReservationInfo.advertiserId()
            );
        }

        cpaReservationUpdater.confirm(
                cpaReservationInfo.reservationId()
        );
    }

    // REFUNDED: 다시 차감 → 확정
    private void confirmRefunded(CpaReservationInfo cpaReservationInfo) {
        int deducted = advertisementQueryPort.deduct(
                cpaReservationInfo.advertisementId(),
                cpaReservationInfo.conversionPrice()
        );

        if (deducted != 1) throw new AdvertisementNotFoundException(
                "해당 광고가 존재하지 않습니다."
                        + " advertisementId: " + cpaReservationInfo.advertisementId()
                        + ", advertiserId: " + cpaReservationInfo.advertiserId()
        );

        cpaReservationUpdater.confirm(
                cpaReservationInfo.reservationId()
        );
    }

    // CONFIRMED: PURCHASE·횟수 확인 → 다시 차감 (과금하면 true)
    private boolean chargeAdditionalPurchase(CpaReservationInfo cpaReservationInfo) {
        if (!cpaReservationInfo.purchase()) return false;

        Long countPurchase = billingReader.countCpa(cpaReservationInfo.impressionId());
        Integer purchaseLimit = billingProperties.conversion().purchaseMaxBillingCount();

        // PURCHASE 제한 검증
        if (countPurchase >= purchaseLimit) return false;

        int deducted = advertisementQueryPort.deduct(
                cpaReservationInfo.advertisementId(),
                cpaReservationInfo.conversionPrice()
        );

        if (deducted != 1) throw new AdvertisementNotFoundException(
                "해당 광고가 존재하지 않습니다."
                        + " advertisementId: " + cpaReservationInfo.advertisementId()
                        + ", reservationId: " + cpaReservationInfo.reservationId()
        );

        return true;
    }
}
