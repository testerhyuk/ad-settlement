package io.github.hyuk.adsettlement.adevent.business;

import io.github.hyuk.adsettlement.adevent.business.event.ConversionCollectedEvent;
import io.github.hyuk.adsettlement.adevent.business.port.AdSelectionQueryPort;
import io.github.hyuk.adsettlement.adevent.business.port.AdvertisementQueryPort;
import io.github.hyuk.adsettlement.adevent.exception.ConversionPeriodExpiredException;
import io.github.hyuk.adsettlement.adevent.exception.ExternalConversionIdConflictException;
import io.github.hyuk.adsettlement.adevent.exception.InvalidConversionTimeException;
import io.github.hyuk.adsettlement.adevent.implement.AdClickReader;
import io.github.hyuk.adsettlement.adevent.implement.AdConversionAppender;
import io.github.hyuk.adsettlement.adevent.implement.AdConversionReader;
import io.github.hyuk.adsettlement.adevent.implement.AdImpressionReader;
import io.github.hyuk.adsettlement.adevent.persistence.AdClick;
import io.github.hyuk.adsettlement.adevent.persistence.AdConversion;
import io.github.hyuk.adsettlement.adevent.presentation.dto.AdConversionRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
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

    @Transactional
    public UUID saveConversion(AdConversionRequest request) {
        // clickId 존재 여부 검증 및 adClick 정보 추출
        AdClick adClick = adClickReader.findByClickId(request.clickId());

        // impressionId 존재 여부 검증 및 adSelectionId 추출
        UUID adSelectionId = adImpressionReader.getAdSelectionIdByImpressionId(adClick.getImpressionId());

        // adSelectionId 존재 여부 검증 및 advertisementId 추출
        Long advertisementId = adSelectionQueryPort.getAdvertisementIdByAdSelectionId(adSelectionId);

        // advertisement 존재 여부 검증 및 advertiserId 추출
        Long advertiserId = advertisementQueryPort.getAdvertiserIdByAdvertisementId(advertisementId);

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

        // 전환 과금 이벤트 발행
        eventPublisher.publishEvent(new ConversionCollectedEvent(
                adClick.getImpressionId(),
                adConversion.getConversionId()
        ));

        return adConversion.getConversionId();
    }
}
