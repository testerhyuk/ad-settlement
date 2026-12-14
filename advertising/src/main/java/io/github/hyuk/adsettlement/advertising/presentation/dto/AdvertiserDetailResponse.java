package io.github.hyuk.adsettlement.advertising.presentation.dto;

import io.github.hyuk.adsettlement.advertising.business.model.AdvertiserDetailResponseModel;

import java.time.Instant;
import java.util.List;

public record AdvertiserDetailResponse(
        Long advertiserId,
        String advertiserName,
        String businessRegistrationNumber,
        Instant createdAt,
        List<AdvertisementResponse> advertisements
) {
    public static AdvertiserDetailResponse from(AdvertiserDetailResponseModel advertiser) {
        return new AdvertiserDetailResponse(
                advertiser.advertiserId(),
                advertiser.advertiserName(),
                advertiser.businessRegistrationNumber(),
                advertiser.createdAt(),
                advertiser.advertisements().stream()
                        .map(AdvertisementResponse::from)
                        .toList()
        );
    }
}
