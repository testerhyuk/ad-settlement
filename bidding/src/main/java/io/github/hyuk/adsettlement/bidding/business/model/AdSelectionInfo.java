package io.github.hyuk.adsettlement.bidding.business.model;

import io.github.hyuk.adsettlement.bidding.persistence.AdSelection;

public record AdSelectionInfo(
        Long advertisementId,
        String advertisementType
) {
    public static AdSelectionInfo from(AdSelection adSelection) {
        return new AdSelectionInfo(
                adSelection.getAdvertisementId(),
                adSelection.getAdvertisementType()
        );
    }
}
