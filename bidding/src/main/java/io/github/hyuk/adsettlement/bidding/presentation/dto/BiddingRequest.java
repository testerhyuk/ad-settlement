package io.github.hyuk.adsettlement.bidding.presentation.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.UUID;

public record BiddingRequest(
        @NotNull
        @Positive
        Long publisherId,
        @NotNull
        @Positive
        Long placementId,
        UUID visitorId
) {
}
