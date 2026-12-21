package io.github.hyuk.adsettlement.advertising.implement;

import io.github.hyuk.adsettlement.advertising.business.model.AdvertiserInfo;
import io.github.hyuk.adsettlement.advertising.persistence.Advertiser;

final class AdvertiserMapper {
    private AdvertiserMapper() {}

    static AdvertiserInfo toInfo(Advertiser advertiser) {
        return new AdvertiserInfo(
                advertiser.getAdvertiserId(),
                advertiser.getAdvertiserName(),
                advertiser.getBusinessRegistrationNumber(),
                advertiser.getStatus().name(),
                advertiser.getCreatedAt()
        );
    }
}
