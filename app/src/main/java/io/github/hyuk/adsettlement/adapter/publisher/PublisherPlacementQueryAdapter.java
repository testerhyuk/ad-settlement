package io.github.hyuk.adsettlement.adapter.publisher;

import io.github.hyuk.adsettlement.bidding.business.port.PublisherPlacementQueryPort;
import io.github.hyuk.adsettlement.publisher.business.PublisherPlacementQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class PublisherPlacementQueryAdapter implements PublisherPlacementQueryPort {
    private final PublisherPlacementQueryService publisherPlacementQueryService;

    @Override
    public void validateActivePlacement(Long publisherId, Long placementId) {
        publisherPlacementQueryService.validateActivePlacement(publisherId, placementId);
    }
}
