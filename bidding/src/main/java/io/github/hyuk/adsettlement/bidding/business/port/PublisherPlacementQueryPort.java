package io.github.hyuk.adsettlement.bidding.business.port;

public interface PublisherPlacementQueryPort {
    void validateActivePlacement(Long publisherId, Long placementId);
}
