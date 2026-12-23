package io.github.hyuk.adsettlement.bidding.business.model;

import java.util.SortedSet;

public record PublisherPlacementQueryResponse(
        Long placementId,
        String format,
        String size,
        SortedSet<String> blockedCategories,
        SortedSet<String> blockedDomains,
        SortedSet<String> topics
) {
}
