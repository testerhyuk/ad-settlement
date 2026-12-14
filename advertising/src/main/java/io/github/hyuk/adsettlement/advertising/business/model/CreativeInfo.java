package io.github.hyuk.adsettlement.advertising.business.model;

import java.time.Instant;

public record CreativeInfo(
        Long creativeId,
        Long advertisementId,
        String format,
        String size,
        String imageUrl,
        Instant createdAt
) {
}
