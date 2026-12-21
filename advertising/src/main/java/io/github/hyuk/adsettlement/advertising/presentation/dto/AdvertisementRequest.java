package io.github.hyuk.adsettlement.advertising.presentation.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.SortedSet;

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

        // 하루에 평균 얼마를 쓸지, 전환 단가 이상
        @NotNull
        @Positive
        @Digits(integer = 19, fraction = 0)
        BigDecimal averageDailyBudget,

        @NotNull
        @Positive
        @Digits(integer = 19, fraction = 0)
        BigDecimal impressionPrice,

        @NotNull
        @Positive
        @Digits(integer = 19, fraction = 0)
        BigDecimal conversionPrice,

        @NotBlank
        String status,

        @NotBlank
        String advertisementType,

        @NotNull
        Instant startedAt,

        @NotNull
        Instant expiredAt,

        @NotBlank
        String landingUrl,

        // 광고 주제 1~2개
        @NotEmpty
        @Size(max = 2)
        SortedSet<String> topics,

        // 민감 카테고리 목록, 일반 광고는 빈 목록
        @NotNull
        SortedSet<String> categories
) {
        @AssertTrue(message = "광고 시작 시각은 종료 시각보다 이전이어야 합니다.")
        public boolean isValidPeriod() {
                return startedAt == null
                        || expiredAt == null
                        || startedAt.isBefore(expiredAt);
        }
}