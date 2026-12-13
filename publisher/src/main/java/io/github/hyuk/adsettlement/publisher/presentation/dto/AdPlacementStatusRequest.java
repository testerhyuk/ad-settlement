package io.github.hyuk.adsettlement.publisher.presentation.dto;

import jakarta.validation.constraints.NotBlank;

public record AdPlacementStatusRequest(
        @NotBlank
        String status
) {
}
