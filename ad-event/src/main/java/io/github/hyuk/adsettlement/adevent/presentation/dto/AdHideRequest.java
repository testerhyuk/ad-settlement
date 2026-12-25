package io.github.hyuk.adsettlement.adevent.presentation.dto;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record AdHideRequest(
        @NotNull
        UUID impressionId,
        @NotNull
        String reason
) {
}
