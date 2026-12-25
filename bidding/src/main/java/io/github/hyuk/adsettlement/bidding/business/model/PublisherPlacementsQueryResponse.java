package io.github.hyuk.adsettlement.bidding.business.model;

import java.util.List;
import java.util.SortedSet;

public record PublisherPlacementsQueryResponse(
        SortedSet<String> topics,
        SortedSet<String> blockedCategories,
        SortedSet<String> blockedDomains,
        List<Placement> placements
) {
    public record Placement(
            Long placementId,
            String format,
            String size
    ) {
    }
}
