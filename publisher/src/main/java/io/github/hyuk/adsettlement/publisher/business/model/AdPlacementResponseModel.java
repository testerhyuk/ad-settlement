package io.github.hyuk.adsettlement.publisher.business.model;

import java.time.Instant;

public record AdPlacementResponseModel(
        Long publisherId,
        Long placementId,
        String placementName,
        String status,
        String format,
        String size,
        Instant createdAt,
        Instant updatedAt
) {
    public static AdPlacementResponseModel from(AdPlacementInfo adPlacementInfo) {
        return new AdPlacementResponseModel(
                adPlacementInfo.publisherId(),
                adPlacementInfo.placementId(),
                adPlacementInfo.placementName(),
                adPlacementInfo.status(),
                adPlacementInfo.format(),
                adPlacementInfo.size(),
                adPlacementInfo.createdAt(),
                adPlacementInfo.updatedAt()
        );
    }
}
