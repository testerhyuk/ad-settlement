package io.github.hyuk.adsettlement.adevent.presentation.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

public record AdConversionRequest(
        @NotNull
        UUID clickId,

        @NotBlank
        @Size(max = 100)
        String externalConversionId,

        @NotNull
        Instant occurredAt
) {
}
