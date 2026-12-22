package io.github.hyuk.adsettlement.bidding.implement;

import io.github.hyuk.adsettlement.bidding.business.model.AdvertisementCandidate;
import io.github.hyuk.adsettlement.bidding.business.model.AdvertisementRankingResult;
import io.github.hyuk.adsettlement.bidding.persistence.AdSelection;
import io.github.hyuk.adsettlement.bidding.persistence.AdSelectionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class AdSelectionAppender {
    private final AdSelectionRepository adSelectionRepository;

    public UUID append(
            AdvertisementRankingResult rankingResult,
            Long publisherId,
            Long placementId,
            UUID visitorId
    ) {
        AdvertisementCandidate candidate = rankingResult.candidate();

        AdSelection adSelection = AdSelection.create(
                candidate.advertisementId(),
                publisherId,
                placementId,
                candidate.advertisementType(),
                candidate.impressionPrice(),
                candidate.conversionPrice(),
                rankingResult.expectedConversionsPerThousandImpressions(),
                rankingResult.expectedEcpm(),
                Instant.now(),
                candidate.expiredAt(),
                candidate.landingUrl(),
                visitorId
        );

        AdSelection saved = adSelectionRepository.save(adSelection);

        return saved.getAdSelectionId();
    }
}
