package io.github.hyuk.adsettlement.bidding.presentation.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record BiddingRequest(
        @NotNull
        @Positive
        Long publisherId,
        @NotNull
        @Positive
        Long placementId
) {
}
