package io.github.hyuk.adsettlement.publisher.business.model;

import java.util.SortedSet;

public record PublisherPlacementResponse(
        Long placementId,
        String format,
        String size,
        SortedSet<String> blockedCategories,
        SortedSet<String> blockedDomains,
        SortedSet<String> topics
) {
    public static PublisherPlacementResponse from(
            PublisherInfo publisherInfo,
            AdPlacementInfo adPlacementInfo
    ) {
        return new PublisherPlacementResponse(
                adPlacementInfo.placementId(),
                adPlacementInfo.format(),
                adPlacementInfo.size(),
                publisherInfo.blockedCategories(),
                publisherInfo.blockedDomains(),
                publisherInfo.topics()
        );
    }
}
