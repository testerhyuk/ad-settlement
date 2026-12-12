package io.github.hyuk.adsettlement.adevent.business;

import io.github.hyuk.adsettlement.adevent.business.event.ImpressionCollectedEvent;
import io.github.hyuk.adsettlement.adevent.business.port.AdSelectionQueryPort;
import io.github.hyuk.adsettlement.adevent.exception.AdSelectionNotFoundException;
import io.github.hyuk.adsettlement.adevent.implement.AdImpressionAppender;
import io.github.hyuk.adsettlement.adevent.implement.AdImpressionReader;
import io.github.hyuk.adsettlement.adevent.persistence.AdImpression;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
        if (!adSelectionQueryPort.existsByAdSelectionId(adSelectionId)) {
            throw new AdSelectionNotFoundException("선정된 광고가 아닙니다.");
        }

        // 2. 노출 정보 생성
        AdImpression adImpression = AdImpression.create(adSelectionId);

        // 3. 원자적 INSERT 시도
        boolean inserted = adImpressionAppender.appendIfAbsent(adImpression);

        // 4. 새로 저장했다면 생성한 ID 반환
        if (inserted) {
            eventPublisher.publishEvent(new ImpressionCollectedEvent(adImpression.getImpressionId()));
            return adImpression.getImpressionId();
        }

        // 5. 이미 존재한다면 기존 ID 반환
        return adImpressionReader.findExistingImpressionId(adSelectionId);
    }
}
