package io.github.hyuk.adsettlement.publisher.business.model;

import java.time.Instant;

public record AdPlacementInfo(
        Long placementId,
        Long publisherId,
        String placementName,
        String status,
        boolean active,
        String format,
        String size,
        Instant createdAt,
        Instant updatedAt
) {
}
