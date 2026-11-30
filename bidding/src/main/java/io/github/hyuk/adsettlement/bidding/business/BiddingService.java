package io.github.hyuk.adsettlement.bidding.business;

import io.github.hyuk.adsettlement.bidding.business.model.AdvertisementCandidate;
import io.github.hyuk.adsettlement.bidding.business.port.AdvertisementCandidatesQueryPort;
import io.github.hyuk.adsettlement.bidding.business.port.PublisherPlacementQueryPort;
import io.github.hyuk.adsettlement.bidding.business.ranking.AdvertisementRanker;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class BiddingService {
    private final PublisherPlacementQueryPort publisherPlacementQueryPort;
    private final AdvertisementCandidatesQueryPort advertisementCandidatesQueryPort;
    private final AdvertisementRanker advertisementRanker;

    public Optional<AdvertisementCandidate> requestAdvertisements(
            Long publisherId,
            Long placementId
    ) {
        // 1. 퍼블리셔 및 광고 지면 검증
        publisherPlacementQueryPort.validateActivePlacement(
                publisherId, placementId
        );

        // 2. 광고 후보 조회
        List<AdvertisementCandidate> candidates =
                advertisementCandidatesQueryPort.findCandidates();

        // 3. 광고 랭킹 산정
        return advertisementRanker.rankSystem(candidates);
    }
}