package io.github.hyuk.adsettlement.billing.business.port;

import java.util.UUID;

public interface AdImpressionQueryPort {
    UUID getAdSelectionIdByImpressionId(UUID impressionId);
}
