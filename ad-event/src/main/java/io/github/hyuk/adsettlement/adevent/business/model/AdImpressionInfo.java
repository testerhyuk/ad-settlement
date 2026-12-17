package io.github.hyuk.adsettlement.adevent.business.model;

import java.time.Instant;
import java.util.UUID;

public record AdImpressionInfo(
        UUID impressionId,
        UUID adSelectionId,
        Instant receivedAt
) {
}
