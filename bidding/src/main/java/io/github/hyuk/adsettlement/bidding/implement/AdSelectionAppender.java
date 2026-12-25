package io.github.hyuk.adsettlement.bidding.implement;

import io.github.hyuk.adsettlement.bidding.business.model.AdvertisementCandidate;
import io.github.hyuk.adsettlement.bidding.business.model.AdvertisementRankingResult;
import io.github.hyuk.adsettlement.bidding.business.properties.BiddingSelectionProperties;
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
    private final BiddingSelectionProperties biddingSelectionProperties;

    public UUID append(
            AdvertisementRankingResult rankingResult,
            Long publisherId,
            Long placementId,
            UUID visitorId,
            Long creativeId
    ) {
        AdvertisementCandidate candidate = rankingResult.candidate();

        Instant selectedAt = Instant.now();

        // 유효 시간 = 뽑힌 시각 + 설정한 시간. 광고가 그 전에 끝나면 광고 종료 시각
        Instant expiresAt = selectedAt.plus(biddingSelectionProperties.validDuration());

        if (candidate.expiredAt().isBefore(expiresAt)) {
            expiresAt = candidate.expiredAt();
        }

        AdSelection adSelection = AdSelection.create(
                candidate.advertisementId(),
                publisherId,
                placementId,
                candidate.advertisementType(),
                candidate.impressionPrice(),
                candidate.conversionPrice(),
                rankingResult.expectedConversionsPerThousandImpressions(),
                rankingResult.expectedEcpm(),
                selectedAt,
                expiresAt,
                candidate.landingUrl(),
                visitorId,
                creativeId
        );

        AdSelection saved = adSelectionRepository.save(adSelection);

        return saved.getAdSelectionId();
    }
}
