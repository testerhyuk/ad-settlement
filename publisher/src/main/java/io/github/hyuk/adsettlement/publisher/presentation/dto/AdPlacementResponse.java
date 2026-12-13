package io.github.hyuk.adsettlement.publisher.presentation.dto;

import io.github.hyuk.adsettlement.publisher.business.model.AdPlacementResponseModel;

import java.time.Instant;

public record AdPlacementResponse(
        Long publisherId,
        Long placementId,
        String placementName,
        String status,
        String format,
        String size,
        Instant createdAt,
        Instant updatedAt
) {
    public static AdPlacementResponse from(AdPlacementResponseModel adPlacement) {
        return new AdPlacementResponse(
                adPlacement.publisherId(),
                adPlacement.placementId(),
                adPlacement.placementName(),
                adPlacement.status(),
                adPlacement.format(),
                adPlacement.size(),
                adPlacement.createdAt(),
                adPlacement.updatedAt()
        );
    }
}
