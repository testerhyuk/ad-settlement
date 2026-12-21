package io.github.hyuk.adsettlement.publisher.presentation.dto;

import io.github.hyuk.adsettlement.publisher.business.model.PublisherDetailResponseModel;

import java.time.Instant;
import java.util.List;
import java.util.SortedSet;

public record PublisherDetailResponse(
        Long publisherId,
        String publisherName,
        String siteUrl,
        String status,
        SortedSet<String> topics,
        SortedSet<String> blockedCategories,
        SortedSet<String> blockedDomains,
        Instant createdAt,
        Instant updatedAt,
        List<AdPlacementResponse> adPlacements
) {
    public static PublisherDetailResponse from(PublisherDetailResponseModel publisherDetailResponseModel) {
        return new PublisherDetailResponse(
                publisherDetailResponseModel.publisherId(),
                publisherDetailResponseModel.publisherName(),
                publisherDetailResponseModel.siteUrl(),
                publisherDetailResponseModel.status(),
                publisherDetailResponseModel.topics(),
                publisherDetailResponseModel.blockedCategories(),
                publisherDetailResponseModel.blockedDomains(),
                publisherDetailResponseModel.createdAt(),
                publisherDetailResponseModel.updatedAt(),
                publisherDetailResponseModel.adPlacements().stream()
                        .map(AdPlacementResponse::from)
                        .toList()
        );
    }
}
