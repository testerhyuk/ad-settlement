package io.github.hyuk.adsettlement.bidding.business.model;

import java.util.UUID;

/**
 * 광고 지면 하나의 선정 결과
 */
public record AdvertisementSelectionResult(
        Long placementId,
        UUID adSelectionId,
        String imageUrl
) {
}
