package io.github.hyuk.adsettlement.advertising.implement;

import io.github.hyuk.adsettlement.advertising.business.model.CreativeInfo;
import io.github.hyuk.adsettlement.advertising.persistence.Creative;

final class CreativeMapper {
    private CreativeMapper() {}

    static CreativeInfo toInfo(Creative creative) {
        return new CreativeInfo(
                creative.getCreativeId(),
                creative.getAdvertisementId(),
                creative.getFormat().name(),
                creative.getSize().name(),
                creative.getImageUrl(),
                creative.getCreatedAt()
        );
    }
}
