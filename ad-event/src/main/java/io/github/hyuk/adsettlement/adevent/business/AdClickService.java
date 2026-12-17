package io.github.hyuk.adsettlement.adevent.business;

import io.github.hyuk.adsettlement.adevent.business.model.AdClickInfo;
import io.github.hyuk.adsettlement.adevent.business.model.AdClickResponseModel;
import io.github.hyuk.adsettlement.adevent.business.port.AdSelectionQueryPort;
import io.github.hyuk.adsettlement.adevent.exception.IdempotencyKeyConflictException;
import io.github.hyuk.adsettlement.adevent.implement.AdClickAppender;
import io.github.hyuk.adsettlement.adevent.implement.AdClickReader;
import io.github.hyuk.adsettlement.adevent.implement.AdImpressionReader;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AdClickService {
    private final AdImpressionReader adImpressionReader;
    private final AdSelectionQueryPort adSelectionQueryPort;
    private final AdClickReader adClickReader;
    private final AdClickAppender adClickAppender;

    @Transactional
    public AdClickResponseModel saveClick(UUID impressionId, UUID idempotencyKey) {
        // 광고 노출 정보로 선정된 광고 아이디 추출
        UUID adSelectionId = adImpressionReader.getAdSelectionIdByImpressionId(impressionId);

        // 선정된 광고 아이디로 리다이렉트할 URL 추출
        String landingUrl = adSelectionQueryPort.getLandingUrl(adSelectionId);

        // 클릭 정보 생성 및 원자적 INSERT 시도
        Optional<AdClickInfo> adClickInfo = adClickAppender.appendIfAbsent(impressionId, idempotencyKey);

        // INSERT 성공시 새로 생성된 clickId와 landingUrl 반환
        if (adClickInfo.isPresent()) {
            return new AdClickResponseModel(
                    adClickInfo.get().clickId(),
                    landingUrl
            );
        }

        // INSERT 되지 않았다면 기존 클릭 ID 반환
        AdClickInfo existingAdClick = adClickReader.findByIdempotencyKey(idempotencyKey);

        if (!existingAdClick.impressionId().equals(impressionId)) {
            throw new IdempotencyKeyConflictException(
                    "동일한 Idempotency-Key로 다른 클릭 요청이 전달되었습니다. idempotencyKey: "
                    + idempotencyKey
            );
        }

        return new AdClickResponseModel(
                existingAdClick.clickId(),
                landingUrl
        );
    }
}
