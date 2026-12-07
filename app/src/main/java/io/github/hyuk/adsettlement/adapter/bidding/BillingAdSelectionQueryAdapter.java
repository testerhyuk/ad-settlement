package io.github.hyuk.adsettlement.adapter.bidding;

import io.github.hyuk.adsettlement.bidding.business.AdSelectionQueryService;
import io.github.hyuk.adsettlement.bidding.business.model.AdSelectionQueryResult;
import io.github.hyuk.adsettlement.bidding.persistence.AdSelection;
import io.github.hyuk.adsettlement.billing.business.model.AdSelectionInfo;
import io.github.hyuk.adsettlement.billing.business.port.AdSelectionQueryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
@RequiredArgsConstructor
public class BillingAdSelectionQueryAdapter implements AdSelectionQueryPort {
    private final AdSelectionQueryService adSelectionQueryService;

    @Override
    public AdSelectionInfo getAdSelection(UUID adSelectionId) {
        AdSelectionQueryResult result =
                adSelectionQueryService.getAdSelectionInfo(adSelectionId);

        return new AdSelectionInfo(
                result.adSelectionId(),
                result.advertisementId(),
                result.advertisementType(),
                result.impressionPrice(),
                result.conversionPrice()
        );
    }
}
