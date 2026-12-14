package io.github.hyuk.adsettlement.advertising.business.model;

import java.time.Instant;

public record CreativeResponseModel(
        Long creativeId,
        Long advertisementId,
        String format,
        String size,
        String imageUrl,
        Instant createdAt
) {
    public static CreativeResponseModel from(CreativeInfo creativeInfo) {
        return new CreativeResponseModel(
                creativeInfo.creativeId(),
                creativeInfo.advertisementId(),
                creativeInfo.format(),
                creativeInfo.size(),
                creativeInfo.imageUrl(),
                creativeInfo.createdAt()
        );
    }
}
