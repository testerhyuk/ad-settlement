package io.github.hyuk.adsettlement.adevent.presentation.dto;

import io.github.hyuk.adsettlement.adevent.business.model.AdClickResponseModel;

import java.util.UUID;

public record AdClickResponse(
        UUID clickId,
        String landingUrl
) {
    public static AdClickResponse from(AdClickResponseModel adClickResponseModel) {
        return new AdClickResponse(
                adClickResponseModel.clickId(),
                adClickResponseModel.landingUrl()
        );
    }
}
