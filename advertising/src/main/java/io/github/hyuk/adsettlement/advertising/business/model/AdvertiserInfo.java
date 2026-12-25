package io.github.hyuk.adsettlement.advertising.business.model;

import java.time.Instant;

public record AdvertiserInfo(
        Long advertiserId,
        String advertiserName,
        String businessRegistrationNumber,
        String status,
        Instant createdAt
) {
}
