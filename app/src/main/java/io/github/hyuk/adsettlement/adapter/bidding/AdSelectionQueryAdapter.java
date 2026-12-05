package io.github.hyuk.adsettlement.adapter.bidding;

import io.github.hyuk.adsettlement.adevent.business.model.AdSelectionAdvertisementInfo;
import io.github.hyuk.adsettlement.adevent.business.model.AdSelectionAdvertisementType;
import io.github.hyuk.adsettlement.bidding.business.AdSelectionQueryService;
import io.github.hyuk.adsettlement.adevent.business.port.AdSelectionQueryPort;
import io.github.hyuk.adsettlement.bidding.business.model.AdSelectionInfo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
@RequiredArgsConstructor
public class AdSelectionQueryAdapter implements AdSelectionQueryPort {
    private final AdSelectionQueryService adSelectionQueryService;

    @Override
    public boolean existsByAdSelectionId(UUID adSelectionId) {
        return adSelectionQueryService.existsByAdSelectionId(adSelectionId);
    }

    @Override
    public String getLandingUrl(UUID adSelectionId) {
        return adSelectionQueryService.getLandingUrl(adSelectionId);
    }

    @Override
    public AdSelectionAdvertisementInfo getAdvertisementIdAndAdvertisementTypeByAdSelectionId(UUID adSelectionId) {
        AdSelectionInfo adSelectionAdvertisementInfo = adSelectionQueryService.getAdvertisementIdAndAdvertisementTypeByAdSelectionId(adSelectionId);

        return AdSelectionAdvertisementInfo.from(
                adSelectionAdvertisementInfo.advertisementId(),
                AdSelectionAdvertisementType.valueOf(
                        adSelectionAdvertisementInfo.advertisementType()
                )
        );
    }
}
