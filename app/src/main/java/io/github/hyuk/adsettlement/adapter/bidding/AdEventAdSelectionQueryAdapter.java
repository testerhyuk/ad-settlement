package io.github.hyuk.adsettlement.adapter.bidding;

import io.github.hyuk.adsettlement.bidding.business.AdSelectionQueryService;
import io.github.hyuk.adsettlement.adevent.business.port.AdSelectionQueryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class AdEventAdSelectionQueryAdapter implements AdSelectionQueryPort {
    private final AdSelectionQueryService adSelectionQueryService;

    @Override
    public String getLandingUrl(UUID adSelectionId) {
        return adSelectionQueryService.getLandingUrl(adSelectionId);
    }

    @Override
    public Long getAdvertisementIdByAdSelectionId(UUID adSelectionId) {
        return adSelectionQueryService.getAdvertisementIdByAdSelectionId(adSelectionId);
    }

    @Override
    public Optional<Instant> findExpiresAt(UUID adSelectionId) {
        return adSelectionQueryService.findExpiresAt(adSelectionId);
    }

    @Override
    public Optional<UUID> findVisitorId(UUID adSelectionId) {
        return adSelectionQueryService.findVisitorId(adSelectionId);
    }
}
