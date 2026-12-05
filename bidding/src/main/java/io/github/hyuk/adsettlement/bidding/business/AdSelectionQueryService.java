package io.github.hyuk.adsettlement.bidding.business;

import io.github.hyuk.adsettlement.bidding.business.model.AdSelectionInfo;
import io.github.hyuk.adsettlement.bidding.exception.AdvertisementIdNotFoundException;
import io.github.hyuk.adsettlement.bidding.persistence.AdSelection;
import io.github.hyuk.adsettlement.bidding.persistence.AdSelectionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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

    public AdSelectionInfo getAdvertisementIdAndAdvertisementTypeByAdSelectionId(UUID adSelectionId) {
        AdSelection adSelection =  adSelectionRepository.findById(adSelectionId)
                                        .orElseThrow(() -> new AdvertisementIdNotFoundException("해당 광고가 존재하지 않습니다."));

        return AdSelectionInfo.from(adSelection);
    }
}
