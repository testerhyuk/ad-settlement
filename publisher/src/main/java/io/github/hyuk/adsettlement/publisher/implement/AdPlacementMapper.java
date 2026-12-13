package io.github.hyuk.adsettlement.publisher.implement;

import io.github.hyuk.adsettlement.publisher.business.model.AdPlacementInfo;
import io.github.hyuk.adsettlement.publisher.persistence.AdPlacement;

final class AdPlacementMapper {
    private AdPlacementMapper() {
    }

    static AdPlacementInfo toInfo(AdPlacement adPlacement) {
        return new AdPlacementInfo(
                adPlacement.getPlacementId(),
                adPlacement.getPublisherId(),
                adPlacement.getPlacementName(),
                adPlacement.getStatus().name(),
                adPlacement.isActive(),
                adPlacement.getFormat().name(),
                adPlacement.getSize().name(),
                adPlacement.getCreatedAt(),
                adPlacement.getUpdatedAt()
        );
    }
}
