package io.github.hyuk.adsettlement.bidding.business;

import io.github.hyuk.adsettlement.bidding.business.model.AdvertisementCandidate;
import io.github.hyuk.adsettlement.bidding.business.model.AdvertisementSelectionResult;
import io.github.hyuk.adsettlement.bidding.business.model.PublisherPlacementQueryResponse;
import io.github.hyuk.adsettlement.bidding.business.port.AdvertisementCandidatesQueryPort;
import io.github.hyuk.adsettlement.bidding.business.port.PublisherPlacementQueryPort;
import io.github.hyuk.adsettlement.bidding.implement.AdvertisementRanker;
import io.github.hyuk.adsettlement.bidding.business.model.AdvertisementRankingResult;
import io.github.hyuk.adsettlement.bidding.implement.AdSelectionAppender;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class BiddingService {
    private final PublisherPlacementQueryPort publisherPlacementQueryPort;
    private final AdvertisementCandidatesQueryPort advertisementCandidatesQueryPort;
    private final AdvertisementRanker advertisementRanker;
    private final AdSelectionAppender adSelectionAppender;

    public Optional<AdvertisementSelectionResult> requestAdvertisements(
            Long publisherId,
            Long placementId,
            UUID visitorId,
            String origin
    ) {
        // 1. 퍼블리셔 및 광고 지면 검증
        PublisherPlacementQueryResponse queryResponse = publisherPlacementQueryPort.validateActivePlacement(
                publisherId,
                placementId,
                origin
        );

        // 2. 광고 후보 조회
        List<AdvertisementCandidate> candidates =
                advertisementCandidatesQueryPort.findCandidates();

        // 3. 광고 랭킹 산정 및 최종 후보 선정
        Optional<AdvertisementRankingResult> rankingResult = advertisementRanker.rankSystem(candidates);

        // 4. 최종 후보 저장
        return rankingResult.map(result -> {
            var adSelectionId = adSelectionAppender.append(
                    result,
                    publisherId,
                    placementId,
                    visitorId
            );

            return new AdvertisementSelectionResult(
                    adSelectionId,
                    result.candidate()
            );
        });
    }
}