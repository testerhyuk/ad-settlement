package io.github.hyuk.adsettlement.publisher.presentation.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AdPlacementRequest(
        @NotBlank
        @Size(max = 100)
        String placementName,

        @NotBlank
        String size
) {
}
