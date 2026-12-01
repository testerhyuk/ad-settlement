package io.github.hyuk.adsettlement.adevent.presentation.dto;

import lombok.NonNull;

import java.util.UUID;

public record AdImpressionRequest(
        @NonNull
        UUID adSelectionId
) {
}
