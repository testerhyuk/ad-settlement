package io.github.hyuk.adsettlement.advertising.presentation.dto;

import jakarta.validation.constraints.NotBlank;

public record CreativeRequest(
        // MEDIUM_RECTANGLE, LEADERBOARD, WIDE_SKYSCRAPER, MOBILE_BANNER 중 하나
        @NotBlank
        String size,

        @NotBlank
        String imageUrl
) {
}
