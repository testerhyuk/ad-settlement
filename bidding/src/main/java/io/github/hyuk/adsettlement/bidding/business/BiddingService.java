package io.github.hyuk.adsettlement.bidding.business;

import io.github.hyuk.adsettlement.bidding.business.port.PublisherPlacementQueryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class BiddingService {
    private final PublisherPlacementQueryPort publisherPlacementQueryPort;

    public void validateAdRequest(Long publisherId, Long placementId) {
        publisherPlacementQueryPort.validateActivePlacement(publisherId, placementId);
    }
}
