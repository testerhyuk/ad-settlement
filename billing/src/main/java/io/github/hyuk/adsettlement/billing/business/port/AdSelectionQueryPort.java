package io.github.hyuk.adsettlement.billing.business.port;

import io.github.hyuk.adsettlement.billing.business.model.AdSelectionInfo;

import java.util.UUID;

public interface AdSelectionQueryPort {
    AdSelectionInfo getAdSelection(UUID adSelectionId);
}
