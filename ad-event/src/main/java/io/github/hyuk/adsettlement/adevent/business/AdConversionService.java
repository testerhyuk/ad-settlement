package io.github.hyuk.adsettlement.adevent.business;

import io.github.hyuk.adsettlement.adevent.business.event.ConversionCollectedEvent;
import io.github.hyuk.adsettlement.adevent.business.model.AdClickInfo;
import io.github.hyuk.adsettlement.adevent.business.model.AdConversionInfo;
import io.github.hyuk.adsettlement.adevent.business.port.AdSelectionQueryPort;
import io.github.hyuk.adsettlement.adevent.business.port.AdvertisementQueryPort;
import io.github.hyuk.adsettlement.adevent.exception.ExternalConversionIdConflictException;
import io.github.hyuk.adsettlement.adevent.implement.*;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
    private final ApplicationEventPublisher eventPublisher;
    private final AdConversionValidator adConversionValidator;

    @Transactional
    public UUID saveConversion(
            UUID clickId,
            String externalConversionId,
            Instant occurredAt,
            Long xAdvertiserId
    ) {
        // clickId 존재 여부 검증 및 adClick 정보 추출
        AdClickInfo adClick = adClickReader.findByClickId(clickId);

        // impressionId 존재 여부 검증 및 adSelectionId 추출
        UUID adSelectionId = adImpressionReader.getAdSelectionIdByImpressionId(adClick.impressionId());

        // adSelectionId 존재 여부 검증 및 advertisementId 추출
        Long advertisementId = adSelectionQueryPort.getAdvertisementIdByAdSelectionId(adSelectionId);

        // advertisement 존재 여부 검증 및 advertiserId 추출
        Long advertiserId = advertisementQueryPort.getAdvertiserIdByAdvertisementId(advertisementId);

        // 광고주 일치 여부 검증
        adConversionValidator.validateAdvertiser(advertiserId, xAdvertiserId, clickId);

        // 클릭 이후에 전환이 발생했는지 검증
        Instant clickedAt = adClick.receivedAt();

        adConversionValidator.validateOccurredAfterClick(clickedAt, occurredAt);

        adConversionValidator.validateNotInFuture(occurredAt);

        // 클릭 이후 7일 이내에 전환됐는지 검증
        adConversionValidator.validateWithinConversionPeriod(clickedAt, occurredAt);

        // 원자적 INSERT
        Optional<AdConversionInfo> insertedAdConversion = adConversionAppender.appendIfAbsent(
                clickId,
                advertiserId,
                externalConversionId,
                occurredAt
        );

        // 전환 저장 시 전환 과금 이벤트 발행
        if (insertedAdConversion.isPresent()) {
            eventPublisher.publishEvent(
                    new ConversionCollectedEvent(
                            adClick.impressionId(),
                            insertedAdConversion.get().conversionId()
                    )
            );

            return insertedAdConversion.get().conversionId();
        }

        // 중복이라면 기존 conversionId 반환
        AdConversionInfo existingAdConversion = adConversionReader.findByAdvertiserIdAndExternalConversionId(
                advertiserId,
                externalConversionId
        );

        if (!existingAdConversion.clickId().equals(adClick.clickId())) {
            throw new ExternalConversionIdConflictException(
                    "동일한 전환 ID로 다른 광고 클릭의 전환이 전달되었습니다. clickId: "
                    + adClick.clickId()
            );
        }

        return existingAdConversion.conversionId();
    }
}
