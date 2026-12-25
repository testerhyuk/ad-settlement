package io.github.hyuk.adsettlement.advertising.presentation.dto;

import io.github.hyuk.adsettlement.advertising.business.model.AdvertiserResponseModel;

import java.time.Instant;

public record AdvertiserResponse(
        Long advertiserId,
        String advertiserName,
        String businessRegistrationNumber,
        String status,
        Instant createdAt
) {
    public static AdvertiserResponse from(AdvertiserResponseModel advertiser) {
        return new AdvertiserResponse(
                advertiser.advertiserId(),
                advertiser.advertiserName(),
                advertiser.businessRegistrationNumber(),
                advertiser.status(),
                advertiser.createdAt()
        );
    }
}
