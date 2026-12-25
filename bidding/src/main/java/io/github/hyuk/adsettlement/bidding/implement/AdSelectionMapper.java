package io.github.hyuk.adsettlement.bidding.implement;

import io.github.hyuk.adsettlement.bidding.business.model.AdSelectionInfo;
import io.github.hyuk.adsettlement.bidding.persistence.AdSelection;

final class AdSelectionMapper {
    private AdSelectionMapper() {}

    static AdSelectionInfo toInfo(AdSelection adSelection) {
        return new AdSelectionInfo(
                adSelection.getAdSelectionId(),
                adSelection.getAdvertisementId(),
                adSelection.getPublisherId(),
                adSelection.getPlacementId(),
                adSelection.getAdvertisementType(),
                adSelection.getImpressionPrice(),
                adSelection.getConversionPrice(),
                adSelection.getSelectedAt(),
                adSelection.getExpiresAt(),
                adSelection.getLandingUrl(),
                adSelection.getVisitorId(),
                adSelection.getExpectedConversionsPerThousandImpressions()
        );
    }
}
