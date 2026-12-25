package io.github.hyuk.adsettlement.bidding.presentation.dto;

import io.github.hyuk.adsettlement.bidding.business.model.AdvertisementSelectionResult;

import java.util.UUID;

/**
 * 광고 지면 하나에 띄울 광고
 * - 퍼블리셔 페이지에 공개되므로 예산, 단가 같은 내부 정보는 담지 않는다
 */
public record BiddingResponse(
        Long placementId,
        UUID adSelectionId,
        String imageUrl
) {
    public static BiddingResponse from(AdvertisementSelectionResult result) {
        return new BiddingResponse(
                result.placementId(),
                result.adSelectionId(),
                result.imageUrl()
        );
    }
}
