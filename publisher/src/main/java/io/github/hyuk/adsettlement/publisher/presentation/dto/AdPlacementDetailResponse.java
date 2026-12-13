package io.github.hyuk.adsettlement.publisher.presentation.dto;

import io.github.hyuk.adsettlement.publisher.business.model.AdPlacementDetailResponseModel;

import java.time.Instant;

public record AdPlacementDetailResponse(
        Long publisherId,
        Long placementId,
        String publisherName,
        String siteUrl,
        String placementName,
        String status,
        String format,
        String size,
        Instant createdAt,
        Instant updatedAt
) {
    public static AdPlacementDetailResponse from(AdPlacementDetailResponseModel adPlacementDetailResponseModel) {
        return new AdPlacementDetailResponse(
                adPlacementDetailResponseModel.publisherId(),
                adPlacementDetailResponseModel.placementId(),
                adPlacementDetailResponseModel.publisherName(),
                adPlacementDetailResponseModel.siteUrl(),
                adPlacementDetailResponseModel.placementName(),
                adPlacementDetailResponseModel.status(),
                adPlacementDetailResponseModel.format(),
                adPlacementDetailResponseModel.size(),
                adPlacementDetailResponseModel.createdAt(),
                adPlacementDetailResponseModel.updatedAt()
        );
    }
}
