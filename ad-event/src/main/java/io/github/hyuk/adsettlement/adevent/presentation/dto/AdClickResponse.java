package io.github.hyuk.adsettlement.adevent.presentation.dto;

import java.util.UUID;

public record AdClickResponse(
        UUID clickId,
        String landingUrl
) {
    public static AdClickResponse from(UUID clickId, String landingUrl) {
        return new AdClickResponse(
                clickId,
                landingUrl
        );
    }
}
