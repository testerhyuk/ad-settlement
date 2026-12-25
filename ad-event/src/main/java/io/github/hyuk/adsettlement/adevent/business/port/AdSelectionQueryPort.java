package io.github.hyuk.adsettlement.adevent.business.port;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface AdSelectionQueryPort {
    String getLandingUrl(UUID adSelectionId);

    Long getAdvertisementIdByAdSelectionId(UUID adSelectionId);

    Optional<Instant> findExpiresAt(UUID adSelectionId);

    Optional<UUID> findVisitorId(UUID adSelectionId);
}
