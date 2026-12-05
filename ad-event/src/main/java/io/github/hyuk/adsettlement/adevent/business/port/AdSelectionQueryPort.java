package io.github.hyuk.adsettlement.adevent.business.port;

import io.github.hyuk.adsettlement.adevent.business.model.AdSelectionAdvertisementInfo;

import java.util.UUID;

public interface AdSelectionQueryPort {
    boolean existsByAdSelectionId(UUID adSelectionId);

    String getLandingUrl(UUID adSelectionId);

    AdSelectionAdvertisementInfo getAdvertisementIdAndAdvertisementTypeByAdSelectionId(UUID adSelectionId);
}
