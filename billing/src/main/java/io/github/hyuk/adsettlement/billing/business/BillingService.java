package io.github.hyuk.adsettlement.billing.business;

import io.github.hyuk.adsettlement.billing.business.model.AdSelectionInfo;
import io.github.hyuk.adsettlement.billing.business.model.BillingDeductionInfo;
import io.github.hyuk.adsettlement.billing.business.model.BillingInfo;
import io.github.hyuk.adsettlement.billing.business.model.CpaReservationInfo;
import io.github.hyuk.adsettlement.billing.business.port.AdImpressionQueryPort;
import io.github.hyuk.adsettlement.billing.business.port.AdSelectionQueryPort;
import io.github.hyuk.adsettlement.billing.business.port.AdvertisementQueryPort;
import io.github.hyuk.adsettlement.billing.business.properties.ReservationProperties;
import io.github.hyuk.adsettlement.billing.exception.AdvertisementNotFoundException;
import io.github.hyuk.adsettlement.billing.implement.BillingAppender;
import io.github.hyuk.adsettlement.billing.implement.CpaReservationAppender;
import io.github.hyuk.adsettlement.billing.persistence.enums.BillingType;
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
    private final ReservationProperties reservationProperties;

    @Transactional
    public BillingDeductionInfo deduct(UUID impressionId) {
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
                impressionId,
                null,
                BillingType.CPM,
                cpm
        );

        // 11. CPA 예약 내역 저장
        //     - cpa_reservation 테이블
        //     - status = RESERVED
        //     - expiresAt = 현재 시각 + 1시간
        Instant expiresAt = billingInfo.createdAt().plus(Duration.ofHours(reservationProperties.expirationDuration()));

        CpaReservationInfo cpaReservationInfo = cpaReservationAppender.saveCpaReservation(
                advertiserId,
                impressionId,
                conversionPrice,
                expiresAt
        );

        // 12. 광고 예산 차감
        //     - budgetAmount -= (CPM + CPA)
        //     - 마이너스 허용
        int deducted = advertisementQueryPort.deduct(adSelectionInfo.advertisementId(), totalDeduction);

        if (deducted != 1) throw new AdvertisementNotFoundException("해당 광고가 존재하지 않습니다.");

        return BillingDeductionInfo.from(billingInfo, cpaReservationInfo);
    }
}
