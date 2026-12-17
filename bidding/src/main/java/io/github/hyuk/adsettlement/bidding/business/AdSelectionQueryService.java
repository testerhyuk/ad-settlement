package io.github.hyuk.adsettlement.bidding.business;

import io.github.hyuk.adsettlement.bidding.business.model.AdSelectionQueryResult;
import io.github.hyuk.adsettlement.bidding.exception.AdSelectionIdNotFoundException;
import io.github.hyuk.adsettlement.bidding.persistence.AdSelection;
import io.github.hyuk.adsettlement.bidding.persistence.AdSelectionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdSelectionQueryService {
    private final AdSelectionRepository adSelectionRepository;

    public boolean existsByAdSelectionId(UUID adSelectionId) {
        return adSelectionRepository.existsById(adSelectionId);
    }

    public String getLandingUrl(UUID adSelectionId) {
        return adSelectionRepository.getLandingUrl(adSelectionId);
    }

    public Long getAdvertisementIdByAdSelectionId(UUID adSelectionId) {
        return adSelectionRepository.findById(adSelectionId)
                .orElseThrow(() -> new AdSelectionIdNotFoundException(
                        "해당 광고가 존재하지 않습니다. adSelectionId: "
                        + adSelectionId
                ))
                .getAdvertisementId();
    }

    public AdSelectionQueryResult getAdSelectionInfo(UUID adSelectionId) {
        AdSelection adSelection = adSelectionRepository.findById(adSelectionId)
                .orElseThrow(() -> new AdSelectionIdNotFoundException(
                        "해당 광고가 존재하지 않습니다. adSelectionId: "
                                + adSelectionId
                ));

        return new AdSelectionQueryResult(
                adSelection.getAdSelectionId(),
                adSelection.getAdvertisementId(),
                adSelection.getAdvertisementType(),
                adSelection.getImpressionPrice(),
                adSelection.getConversionPrice()
        );
    }

    public Optional<Instant> findExpiresAt(UUID adSelectionId) {
        return adSelectionRepository.findById(adSelectionId)
                .map(AdSelection::getExpiresAt);
    }
}
