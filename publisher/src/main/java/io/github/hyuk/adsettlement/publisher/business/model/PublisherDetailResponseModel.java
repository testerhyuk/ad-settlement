package io.github.hyuk.adsettlement.publisher.business.model;

import java.time.Instant;
import java.util.List;
import java.util.SortedSet;

public record PublisherDetailResponseModel(
        Long publisherId,
        String publisherName,
        String siteUrl,
        String status,
        SortedSet<String> topics,
        SortedSet<String> blockedCategories,
        SortedSet<String> blockedDomains,
        Instant createdAt,
        Instant updatedAt,
        List<AdPlacementResponseModel> adPlacements
) {
    public static PublisherDetailResponseModel from(
            PublisherInfo publisherInfo,
            List<AdPlacementInfo> adPlacementInfoList
    ) {
        return new PublisherDetailResponseModel(
                publisherInfo.publisherId(),
                publisherInfo.publisherName(),
                publisherInfo.siteUrl(),
                publisherInfo.status(),
                publisherInfo.topics(),
                publisherInfo.blockedCategories(),
                publisherInfo.blockedDomains(),
                publisherInfo.createdAt(),
                publisherInfo.updatedAt(),
                adPlacementInfoList.stream()
                        .map(AdPlacementResponseModel::from)
                        .toList()
        );
    }
}
