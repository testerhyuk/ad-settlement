package io.github.hyuk.adsettlement.bidding.business.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * 광고 선정 기록
 * - 랭킹 값(예상 전환 수, 예상 eCPM)은 지금 읽는 곳이 없어 넣지 않았다. 필요해지면 추가한다
 */
public record AdSelectionInfo(
        UUID adSelectionId,
        Long advertisementId,
        Long publisherId,
        Long placementId,
        String advertisementType,
        BigDecimal impressionPrice,
        BigDecimal conversionPrice,
        Instant selectedAt,
        Instant expiresAt,
        String landingUrl,
        UUID visitorId
) {
}
