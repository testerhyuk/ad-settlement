package io.github.hyuk.adsettlement.bidding.business.port;

import io.github.hyuk.adsettlement.bidding.business.model.PublisherPlacementQueryResponse;

public interface PublisherPlacementQueryPort {
    PublisherPlacementQueryResponse validateActivePlacement(Long publisherId, Long placementId, String origin);
}
