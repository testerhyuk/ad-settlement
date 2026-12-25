package io.github.hyuk.adsettlement.bidding.business.port;

import io.github.hyuk.adsettlement.bidding.business.model.PublisherPlacementsQueryResponse;

import java.util.List;

public interface PublisherPlacementQueryPort {
    PublisherPlacementsQueryResponse validateActivePlacements(
            Long publisherId,
            List<Long> placementIds,
            String origin
    );
}
