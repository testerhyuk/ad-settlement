package io.github.hyuk.adsettlement.advertising.presentation.dto;

import io.github.hyuk.adsettlement.advertising.persistence.enums.AdvertisementStatus;
import io.github.hyuk.adsettlement.advertising.persistence.enums.AdvertisementType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;

public record AdvertisementRequest(
        @NotNull
        @Positive
        Long advertiserId,

        @NotBlank
        @Size(max = 100)
        String advertisementName,

        @NotNull
        BigDecimal budgetAmount,

        @NotNull
        BigDecimal impressionPrice,

        @NotNull
        BigDecimal conversionPrice,

        @NotNull
        AdvertisementStatus status,

        @NotNull
        AdvertisementType advertisementType,

        @NotNull
        Instant startedAt,

        @NotNull
        Instant expiredAt
) {
}