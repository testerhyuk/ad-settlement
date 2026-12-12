package io.github.hyuk.adsettlement.advertising.presentation.dto;

import io.github.hyuk.adsettlement.advertising.persistence.enums.AdvertisementStatus;
import io.github.hyuk.adsettlement.advertising.persistence.enums.AdvertisementType;
import jakarta.validation.constraints.*;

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
        @Positive
        BigDecimal budgetAmount,

        @NotNull
        @Positive
        @Digits(integer = 19, fraction = 0)
        BigDecimal impressionPrice,

        @NotNull
        @Positive
        @Digits(integer = 19, fraction = 0)
        BigDecimal conversionPrice,

        @NotNull
        AdvertisementStatus status,

        @NotNull
        AdvertisementType advertisementType,

        @NotNull
        Instant startedAt,

        @NotNull
        Instant expiredAt,

        @NotBlank
        String landingUrl
) {
        @AssertTrue(message = "광고 시작 시각은 종료 시각보다 이전이어야 합니다.")
        public boolean isValidPeriod() {
                return startedAt == null
                        || expiredAt == null
                        || startedAt.isBefore(expiredAt);
        }
}