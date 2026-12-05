package io.github.hyuk.adsettlement.adevent.business.model;

public record AdSelectionAdvertisementInfo(
        Long advertisementId,
        AdSelectionAdvertisementType advertisementType
) {
    public static AdSelectionAdvertisementInfo from(Long advertisementId, AdSelectionAdvertisementType advertisementType) {
        return new AdSelectionAdvertisementInfo(
                advertisementId,
                advertisementType
        );
    }
}
