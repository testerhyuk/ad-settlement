package io.github.hyuk.adsettlement.billing.business;

import io.github.hyuk.adsettlement.billing.business.model.*;
import io.github.hyuk.adsettlement.billing.business.port.AdImpressionQueryPort;
import io.github.hyuk.adsettlement.billing.business.port.AdSelectionQueryPort;
import io.github.hyuk.adsettlement.billing.business.port.AdvertisementQueryPort;
import io.github.hyuk.adsettlement.billing.business.properties.BillingProperties;
import io.github.hyuk.adsettlement.billing.exception.AdvertisementNotFoundException;
import io.github.hyuk.adsettlement.billing.exception.ReservationStatusUpdatedFailedException;
import io.github.hyuk.adsettlement.billing.implement.BillingAppender;
import io.github.hyuk.adsettlement.billing.implement.BillingReader;
import io.github.hyuk.adsettlement.billing.implement.CpaReservationAppender;
import io.github.hyuk.adsettlement.billing.implement.CpaReservationReader;
import io.github.hyuk.adsettlement.billing.persistence.enums.AdvertisementType;
import io.github.hyuk.adsettlement.billing.persistence.enums.BillingType;
import io.github.hyuk.adsettlement.billing.persistence.enums.ReservationStatus;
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

    @Transactional
    public void deduct(UUID impressionId) {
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
            - CPA 예약 금액 = conversionPrice (1회분)
            - 총 차감액 = CPM + CPA
        */
        BigDecimal cpm = impressionPrice.divide(BigDecimal.valueOf(1000), 3, RoundingMode.UNNECESSARY);
        BigDecimal totalDeduction = cpm.add(conversionPrice);

        // 10. CPM 과금 내역 저장
        //     - billing 테이블
        //     - billingType = CPM
        BillingInfo billingInfo = billingAppender.saveBilling(
                advertiserId,
                adSelectionInfo.advertisementId(),
                impressionId,
                null,
                BillingType.CPM,
                cpm
        );

        // 11. CPA 예약 내역 저장
        //     - cpa_reservation 테이블
        //     - status = RESERVED
        //     - expiresAt = 현재 시각 + 1시간
        //     - 광고 ID, 광고 타입은 선정 시점 값을 스냅샷으로 저장
        Instant expiresAt = billingInfo.createdAt().plus(Duration.ofHours(billingProperties.reservation().expirationDuration()));
        AdvertisementType advertisementType = AdvertisementType.valueOf(adSelectionInfo.advertisementType());

        cpaReservationAppender.saveCpaReservation(
                advertiserId,
                adSelectionInfo.advertisementId(),
                advertisementType,
                impressionId,
                conversionPrice,
                expiresAt
        );

        // 12. 광고 예산 차감
        //     - budgetAmount -= (CPM + CPA)
        //     - 마이너스 허용
        int deducted = advertisementQueryPort.deduct(adSelectionInfo.advertisementId(), totalDeduction);

        if (deducted != 1) throw new AdvertisementNotFoundException("해당 광고가 존재하지 않습니다.");
    }

    @Transactional
    public void deductCpa(UUID impressionId, UUID conversionId) {
        CpaReservationInfo cpaReservationInfo = cpaReservationReader.findByImpressionIdForUpdate(impressionId);

        deductCpaByReservationStatus(cpaReservationInfo, conversionId);
    }

    private void deductCpaByReservationStatus(CpaReservationInfo cpaReservationInfo, UUID conversionId) {
        ReservationStatus status = cpaReservationInfo.status();

        if (status.equals(ReservationStatus.RESERVED)) {
            boolean updated = cpaReservationAppender.updateReservationStatus(
                    cpaReservationInfo.reservationId(),
                    ReservationStatus.CONFIRMED
            );

            if (!updated) throw new ReservationStatusUpdatedFailedException(
                    "상태 업데이트에 실패했습니다 reservationId=" + cpaReservationInfo.reservationId()
            );
        } else if (status.equals(ReservationStatus.REFUNDED)) {
            Long advertisementId = cpaReservationInfo.advertisementId();
            BigDecimal reservedAmount = cpaReservationInfo.reservationAmount();

            int deducted = advertisementQueryPort.deduct(advertisementId, reservedAmount);

            if (deducted != 1) throw new AdvertisementNotFoundException("해당 광고가 존재하지 않습니다.");

            boolean updated = cpaReservationAppender.updateReservationStatus(
                    cpaReservationInfo.reservationId(),
                    ReservationStatus.CONFIRMED
            );

            if (!updated) throw new ReservationStatusUpdatedFailedException(
                    "상태 업데이트에 실패했습니다 reservationId=" + cpaReservationInfo.reservationId()
            );
        } else if (status.equals(ReservationStatus.CONFIRMED)) {
            Long countPurchase = billingReader.countByImpressionIdAndBillingType(
                    cpaReservationInfo.impressionId(),
                    BillingType.CPA
            );

            Integer purchaseLimit = billingProperties.conversion().purchaseMaxBillingCount();
            AdvertisementType advertisementType = cpaReservationInfo.advertisementType();

            // PURCHASE 제한 검증
            if (advertisementType != AdvertisementType.PURCHASE || countPurchase >= purchaseLimit) {
                return;
            }

            Long advertisementId = cpaReservationInfo.advertisementId();
            BigDecimal reservedAmount = cpaReservationInfo.reservationAmount();

            int deducted = advertisementQueryPort.deduct(advertisementId, reservedAmount);

            if (deducted != 1) throw new AdvertisementNotFoundException("해당 광고가 존재하지 않습니다.");
        }

        billingAppender.saveBilling(
                cpaReservationInfo.advertiserId(),
                cpaReservationInfo.advertisementId(),
                cpaReservationInfo.impressionId(),
                conversionId,
                BillingType.CPA,
                cpaReservationInfo.reservationAmount()
        );
    }
}
