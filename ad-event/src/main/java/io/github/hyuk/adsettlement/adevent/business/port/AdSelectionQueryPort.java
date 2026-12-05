package io.github.hyuk.adsettlement.adevent.business.port;

import java.util.UUID;

public interface AdSelectionQueryPort {
    boolean existsByAdSelectionId(UUID adSelectionId);

    String getLandingUrl(UUID adSelectionId);

    Long getAdvertisementIdByAdSelectionId(UUID adSelectionId);
}
