package io.github.hyuk.adsettlement.adevent.business;

import io.github.hyuk.adsettlement.adevent.business.event.ImpressionCollectedEvent;
import io.github.hyuk.adsettlement.adevent.business.model.AdImpressionInfo;
import io.github.hyuk.adsettlement.adevent.business.port.AdSelectionQueryPort;
import io.github.hyuk.adsettlement.adevent.exception.AdSelectionExpiredException;
import io.github.hyuk.adsettlement.adevent.exception.AdSelectionNotFoundException;
import io.github.hyuk.adsettlement.adevent.implement.AdImpressionAppender;
import io.github.hyuk.adsettlement.adevent.implement.AdImpressionReader;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AdImpressionService {
    private final AdSelectionQueryPort adSelectionQueryPort;
    private final AdImpressionReader adImpressionReader;
    private final AdImpressionAppender adImpressionAppender;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public UUID saveImpression(UUID adSelectionId) {
        // 1. bidding 모듈에서 adSelectionId 존재 여부 검증
        Instant expiresAt = adSelectionQueryPort.findExpiresAt(adSelectionId)
                .orElseThrow(() -> new AdSelectionNotFoundException(
                        "선정된 광고가 아닙니다. adSelectionId: "
                        + adSelectionId
                ));

        Instant now = Instant.now();

        if (now.isAfter(expiresAt)) {
            throw new AdSelectionExpiredException(
                    "유효 시간이 지난 광고입니다. adSelectionId: " + adSelectionId
                    + ", expiresAt: " + expiresAt
                    + ", now: " + now
            );
        }

        // 2. AdImpression 노출 정보 생성 및 원자적 INSERT 시도
        Optional<AdImpressionInfo> adImpressionInfo = adImpressionAppender.appendIfAbsent(adSelectionId);

        // 3. 새로 저장했다면 생성한 ID 반환
        if (adImpressionInfo.isPresent()) {
            eventPublisher.publishEvent(
                    new ImpressionCollectedEvent(
                            adImpressionInfo.get().impressionId()
                    )
            );

            return adImpressionInfo.get().impressionId();
        }

        // 4. 이미 존재한다면 기존 ID 반환
        return adImpressionReader.findExistingImpressionId(adSelectionId);
    }
}
