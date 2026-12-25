package io.github.hyuk.adsettlement.advertising.business.model;

import java.time.Instant;

public record AdvertiserResponseModel(
        Long advertiserId,
        String advertiserName,
        String businessRegistrationNumber,
        String status,
        Instant createdAt
) {
    public static AdvertiserResponseModel from(AdvertiserInfo advertiserInfo) {
        return new AdvertiserResponseModel(
                advertiserInfo.advertiserId(),
                advertiserInfo.advertiserName(),
                advertiserInfo.businessRegistrationNumber(),
                advertiserInfo.status(),
                advertiserInfo.createdAt()
        );
    }
}
