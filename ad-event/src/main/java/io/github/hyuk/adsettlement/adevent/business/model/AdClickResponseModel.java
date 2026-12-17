package io.github.hyuk.adsettlement.adevent.business.model;

import java.util.UUID;

public record AdClickResponseModel(
        UUID clickId,
        String landingUrl
) {
}
