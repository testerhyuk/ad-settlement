package io.github.hyuk.adsettlement.advertising.business.model;

import java.time.Instant;
import java.util.List;

public record AdvertiserDetailResponseModel(
        Long advertiserId,
        String advertiserName,
        String businessRegistrationNumber,
        String status,
        Instant createdAt,
        List<AdvertisementResponseModel> advertisements
) {
    public static AdvertiserDetailResponseModel from(
            AdvertiserInfo advertiserInfo,
            List<AdvertisementInfo> advertisementInfoList
    ) {
        return new AdvertiserDetailResponseModel(
                advertiserInfo.advertiserId(),
                advertiserInfo.advertiserName(),
                advertiserInfo.businessRegistrationNumber(),
                advertiserInfo.status(),
                advertiserInfo.createdAt(),
                advertisementInfoList.stream()
                        .map(AdvertisementResponseModel::from)
                        .toList()
        );
    }
}
