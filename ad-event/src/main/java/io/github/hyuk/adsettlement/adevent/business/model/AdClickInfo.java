package io.github.hyuk.adsettlement.adevent.business.model;

import java.time.Instant;
import java.util.UUID;

public record AdClickInfo(
        UUID clickId,
        UUID impressionId,
        Instant receivedAt
) {
}
