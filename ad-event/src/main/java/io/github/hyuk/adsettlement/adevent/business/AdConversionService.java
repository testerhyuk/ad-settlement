package io.github.hyuk.adsettlement.adevent.business;

import io.github.hyuk.adsettlement.adevent.business.model.AdSelectionAdvertisementInfo;
import io.github.hyuk.adsettlement.adevent.business.model.AdSelectionAdvertisementType;
import io.github.hyuk.adsettlement.adevent.business.port.AdSelectionQueryPort;
import io.github.hyuk.adsettlement.adevent.business.port.AdvertisementQueryPort;
import io.github.hyuk.adsettlement.adevent.exception.ConversionPeriodExpiredException;
import io.github.hyuk.adsettlement.adevent.exception.ExternalConversionIdConflictException;
import io.github.hyuk.adsettlement.adevent.exception.InvalidConversionTimeException;
import io.github.hyuk.adsettlement.adevent.exception.PurchaseConversionLimitExceededException;
import io.github.hyuk.adsettlement.adevent.implement.AdClickReader;
import io.github.hyuk.adsettlement.adevent.implement.AdConversionAppender;
import io.github.hyuk.adsettlement.adevent.implement.AdConversionReader;
import io.github.hyuk.adsettlement.adevent.implement.AdImpressionReader;
import io.github.hyuk.adsettlement.adevent.persistence.AdClick;
import io.github.hyuk.adsettlement.adevent.persistence.AdConversion;
import io.github.hyuk.adsettlement.adevent.presentation.dto.AdConversionRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AdConversionService {
    private final AdClickReader adClickReader;
    private final AdImpressionReader adImpressionReader;
    private final AdSelectionQueryPort adSelectionQueryPort;
    private final AdvertisementQueryPort advertisementQueryPort;
    private final AdConversionAppender adConversionAppender;
    private final AdConversionReader adConversionReader;

    @Transactional
    public UUID saveConversion(AdConversionRequest request) {
        // clickId 존재 여부 검증 및 adClick 정보 추출
        AdClick adClick = adClickReader.findByClickIdForUpdate(request.clickId());

        // impressionId 존재 여부 검증 및 adSelectionId 추출
        UUID adSelectionId = adImpressionReader.getAdSelectionIdByImpressionId(adClick.getImpressionId());

        // adSelectionId 존재 여부 검증 및 advertisementId 추출
        AdSelectionAdvertisementInfo adSelectionInfo = adSelectionQueryPort.getAdvertisementIdAndAdvertisementTypeByAdSelectionId(adSelectionId);

        // advertisement 존재 여부 검증 및 advertiserId 추출
        Long advertiserId = advertisementQueryPort.getAdvertiserIdByAdvertisementId(adSelectionInfo.advertisementId());

        // TODO: 광고주 인증 기능 추가 후 광고주 일치 여부 검증

        // 클릭 이후에 전환이 발생했는지 검증
        Instant clickedAt = adClick.getReceivedAt();
        Instant occurredAt = request.occurredAt();

        if (!occurredAt.isAfter(clickedAt)) {
            throw new InvalidConversionTimeException("전환 발생 시각은 클릭 시각보다 늦어야 합니다.");
        }

        // 클릭 이후 7일 이내에 전환됐는지 검증
        if (occurredAt.isAfter(clickedAt.plus(Duration.ofDays(7)))) {
            throw new ConversionPeriodExpiredException("전환 인정 기간인 7일이 초과되었습니다.");
        }

        // 기존 전환 여부 확인
        Optional<AdConversion> existingConversion = adConversionReader.findOptionalByAdvertiserIdAndExternalConversionId(
                advertiserId,
                request.externalConversionId()
        );

        if (existingConversion.isPresent()) {
            AdConversion existing = existingConversion.get();

            if (!existing.getClickId().equals(adClick.getClickId())) {
                throw new ExternalConversionIdConflictException(
                        "동일한 전환 ID로 다른 광고 클릭의 전환이 전달되었습니다."
                );
            }

            return existing.getConversionId();
        }

        // PURCHASE 5회일 시 null 반환
        if (adSelectionInfo.advertisementType() == AdSelectionAdvertisementType.PURCHASE) {
            long conversionCount = adConversionReader.countByClickId(adClick.getClickId());

            if (conversionCount >= 5) {
                throw new PurchaseConversionLimitExceededException("클릭당 구매 전환은 최대 5건까지 등록할 수 있습니다.");
            }
        }

        // 원자적 INSERT
        AdConversion adConversion = AdConversion.create(
                adClick.getClickId(),
                advertiserId,
                request.externalConversionId(),
                occurredAt
        );

        boolean inserted = adConversionAppender.appendIfAbsent(adConversion);

        // 중복이라면 기존 conversionId 반환
        if (!inserted) {
            AdConversion existingAdConversion =
                    adConversionReader.findByAdvertiserIdAndExternalConversionId(
                            advertiserId,
                            request.externalConversionId()
                    );

            // 동일한 전환 ID를 다른 클릭에 사용하는 경우
            if (!existingAdConversion.getClickId().equals(adClick.getClickId())) {
                throw new ExternalConversionIdConflictException(
                        "동일한 전환 ID로 다른 광고 클릭의 전환이 전달되었습니다."
                );
            }

            return existingAdConversion.getConversionId();
        }

        return adConversion.getConversionId();
    }
}
