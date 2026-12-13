package io.github.hyuk.adsettlement.publisher.implement;

import io.github.hyuk.adsettlement.publisher.business.model.AdPlacementInfo;
import io.github.hyuk.adsettlement.publisher.exception.AdPlacementNotFoundException;
import io.github.hyuk.adsettlement.publisher.exception.InvalidAdPlacementStatusException;
import io.github.hyuk.adsettlement.publisher.persistence.AdPlacement;
import io.github.hyuk.adsettlement.publisher.persistence.AdPlacementRepository;
import io.github.hyuk.adsettlement.publisher.persistence.enums.AdPlacementStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AdPlacementUpdater {
    private final AdPlacementRepository adPlacementRepository;

    public AdPlacementInfo updateStatus(Long adPlacementId, String status) {
        AdPlacementStatus adPlacementStatus;

        try {
            adPlacementStatus = AdPlacementStatus.valueOf(status);
        } catch (IllegalArgumentException exception) {
            throw new InvalidAdPlacementStatusException("잘못된 광고 지면 상태값입니다.");
        }

        AdPlacement adPlacement = adPlacementRepository.findById(adPlacementId)
                .orElseThrow(() -> new AdPlacementNotFoundException("광고 지면이 존재하지 않습니다."));

        adPlacement.updateStatus(adPlacementStatus);

        adPlacementRepository.flush();

        return AdPlacementMapper.toInfo(adPlacement);
    }
}
