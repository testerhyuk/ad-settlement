package io.github.hyuk.adsettlement.publisher.business.model;

import java.time.Instant;

public record AdPlacementDetailResponseModel(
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
    public static AdPlacementDetailResponseModel from(AdPlacementInfo adPlacementInfo, PublisherInfo publisherInfo) {
        return new AdPlacementDetailResponseModel(
                adPlacementInfo.publisherId(),
                adPlacementInfo.placementId(),
                publisherInfo.publisherName(),
                publisherInfo.siteUrl(),
                adPlacementInfo.placementName(),
                adPlacementInfo.status(),
                adPlacementInfo.format(),
                adPlacementInfo.size(),
                adPlacementInfo.createdAt(),
                adPlacementInfo.updatedAt()
        );
    }
}
