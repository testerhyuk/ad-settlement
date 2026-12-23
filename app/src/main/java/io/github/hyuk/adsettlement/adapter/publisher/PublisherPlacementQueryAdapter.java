package io.github.hyuk.adsettlement.adapter.publisher;

import io.github.hyuk.adsettlement.bidding.business.model.PublisherPlacementQueryResponse;
import io.github.hyuk.adsettlement.bidding.business.port.PublisherPlacementQueryPort;
import io.github.hyuk.adsettlement.publisher.business.PublisherPlacementQueryService;
import io.github.hyuk.adsettlement.publisher.business.model.PublisherPlacementResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class PublisherPlacementQueryAdapter implements PublisherPlacementQueryPort {
    private final PublisherPlacementQueryService publisherPlacementQueryService;

    @Override
    public PublisherPlacementQueryResponse validateActivePlacement(Long publisherId, Long placementId, String origin) {
        PublisherPlacementResponse response = publisherPlacementQueryService.validateActivePlacement(
                publisherId,
                placementId,
                origin
        );

        return new PublisherPlacementQueryResponse(
                response.placementId(),
                response.format(),
                response.size(),
                response.blockedCategories(),
                response.blockedDomains(),
                response.topics()
        );
    }
}
