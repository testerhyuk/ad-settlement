package io.github.hyuk.adsettlement.adapter.adevent;

import io.github.hyuk.adsettlement.adevent.business.AdImpressionQueryService;
import io.github.hyuk.adsettlement.billing.business.port.AdImpressionQueryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
@RequiredArgsConstructor
public class AdImpressionQueryAdapter implements AdImpressionQueryPort {
    private final AdImpressionQueryService adImpressionQueryService;

    @Override
    public UUID getAdSelectionIdByImpressionId(UUID impressionId) {
        return adImpressionQueryService.getAdSelectionIdByImpressionId(impressionId);
    }
}
