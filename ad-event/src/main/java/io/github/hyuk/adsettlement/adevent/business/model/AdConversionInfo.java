package io.github.hyuk.adsettlement.adevent.business.model;

import java.time.Instant;
import java.util.UUID;

public record AdConversionInfo(
        UUID conversionId,
        UUID clickId,
        Long advertiserId,
        String externalConversionId,
        Instant occurredAt,
        Instant receivedAt
) {
}
