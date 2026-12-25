package io.github.hyuk.adsettlement.bidding.business.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * 광고 선정 기록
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
        UUID visitorId,
        BigDecimal expectedConversionsPerThousandImpressions
) {
}
