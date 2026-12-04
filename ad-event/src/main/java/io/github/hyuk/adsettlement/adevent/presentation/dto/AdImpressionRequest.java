package io.github.hyuk.adsettlement.adevent.presentation.dto;

import jakarta.annotation.Nonnull;

import java.util.UUID;

public record AdImpressionRequest(
        @Nonnull
        UUID adSelectionId
) {
}
