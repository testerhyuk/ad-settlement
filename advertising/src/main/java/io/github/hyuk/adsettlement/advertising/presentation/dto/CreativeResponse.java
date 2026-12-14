package io.github.hyuk.adsettlement.advertising.presentation.dto;

import io.github.hyuk.adsettlement.advertising.business.model.CreativeResponseModel;

import java.time.Instant;

public record CreativeResponse(
        Long creativeId,
        Long advertisementId,
        String format,
        String size,
        String imageUrl,
        Instant createdAt
) {
    public static CreativeResponse from(CreativeResponseModel creative) {
        return new CreativeResponse(
                creative.creativeId(),
                creative.advertisementId(),
                creative.format(),
                creative.size(),
                creative.imageUrl(),
                creative.createdAt()
        );
    }
}
