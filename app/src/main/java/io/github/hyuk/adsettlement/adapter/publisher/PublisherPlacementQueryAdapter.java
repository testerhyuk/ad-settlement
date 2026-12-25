package io.github.hyuk.adsettlement.adapter.publisher;

import io.github.hyuk.adsettlement.bidding.business.model.PublisherPlacementsQueryResponse;
import io.github.hyuk.adsettlement.bidding.business.port.PublisherPlacementQueryPort;
import io.github.hyuk.adsettlement.publisher.business.PublisherPlacementQueryService;
import io.github.hyuk.adsettlement.publisher.business.model.PublisherPlacementsResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class PublisherPlacementQueryAdapter implements PublisherPlacementQueryPort {
    private final PublisherPlacementQueryService publisherPlacementQueryService;

    @Override
    public PublisherPlacementsQueryResponse validateActivePlacements(
            Long publisherId,
            List<Long> placementIds,
            String origin
    ) {
        PublisherPlacementsResponse response = publisherPlacementQueryService.validateActivePlacements(
                publisherId,
                placementIds,
                origin
        );

        return new PublisherPlacementsQueryResponse(
                response.topics(),
                response.blockedCategories(),
                response.blockedDomains(),
                response.placements().stream()
                        .map(placement -> new PublisherPlacementsQueryResponse.Placement(
                                placement.placementId(),
                                placement.format(),
                                placement.size()
                        ))
                        .toList()
        );
    }
}
