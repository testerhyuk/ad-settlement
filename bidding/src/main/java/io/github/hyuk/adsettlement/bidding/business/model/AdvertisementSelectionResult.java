package io.github.hyuk.adsettlement.bidding.business.model;

import java.util.UUID;

public record AdvertisementSelectionResult(
        UUID adSelectionId,
        AdvertisementCandidate candidate
) {
}