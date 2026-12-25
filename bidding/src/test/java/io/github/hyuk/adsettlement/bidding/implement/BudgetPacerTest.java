package io.github.hyuk.adsettlement.bidding.implement;

import io.github.hyuk.adsettlement.bidding.business.model.AdvertisementCandidate;
import io.github.hyuk.adsettlement.bidding.business.model.AdvertisementSpend;
import io.github.hyuk.adsettlement.bidding.business.properties.BiddingPacingProperties;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.random.RandomGenerator;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 평균 일일예산은 모두 10,000원이다 (하루 한도 20,000원, 월 한도 304,000원)
 */
@DisplayName("예산 페이싱 테스트")
class BudgetPacerTest {
    private static final long BUDGET = 10_000;

    // 확률로는 빠지지 않는 난수 (최대 확률보다 크다). 한도만 확인할 때 쓴다
    private static final double NEVER_THROTTLED = 0.99;

    // application.yml과 같은 값
    private static final List<BigDecimal> HOURLY_WEIGHTS = Stream.of(
            "3.29", "2.42", "2.03", "1.86", "1.85", "1.97", "2.33", "2.96", "3.90", "5.49", "5.87", "5.82",
            "5.01", "5.63", "5.74", "5.80", "5.77", "5.51", "4.69", "4.57", "4.58", "4.63", "4.40", "3.90"
    ).map(BigDecimal::new).toList();

    // 0시에는 오늘의 계획이 0원이라, 쓴 돈이 그대로 앞서 쓴 돈이 된다
    private static final Instant FIRST_DAY_MIDNIGHT = kst("2026-12-01T00:00:00");
    private static final Instant THIRD_DAY_MIDNIGHT = kst("2026-12-03T00:00:00");

    // ===== 한도 =====

    @ParameterizedTest
    @CsvSource({
            "19999, true",
            "20000, false",
            "20001, false"
    })
    @DisplayName("오늘 쓴 돈이 하루 한도에 닿으면 제외한다")
    void dailyLimit(long today, boolean passed) {
        assertThat(passes(spend(today, today), kst("2026-12-23T13:30:00"), NEVER_THROTTLED)).isEqualTo(passed);
    }

    @ParameterizedTest
    @CsvSource({
            "303999, true",
            "304000, false",
            "304001, false"
    })
    @DisplayName("이번 달 쓴 돈이 월 한도에 닿으면 오늘 쓴 돈이 없어도 제외한다")
    void monthlyLimit(long thisMonth, boolean passed) {
        assertThat(passes(spend(0, thisMonth), kst("2026-12-23T13:30:00"), NEVER_THROTTLED)).isEqualTo(passed);
    }

    @Test
    @DisplayName("이번 달 앞서 쓴 돈은 하루 한도 확인에 넣지 않는다")
    void monthOverIsNotInDailyLimit() {
        // 어제까지 계획보다 25,000원 앞섰다. 오늘 쓴 돈으로 세면 하루 한도를 넘는다
        assertThat(passes(spend(0, 45_000), THIRD_DAY_MIDNIGHT, NEVER_THROTTLED)).isTrue();
    }

    // ===== 건너뛸 확률 =====

    @ParameterizedTest
    @CsvSource({
            "0,     0",
            "2000,  0.2",
            "5000,  0.5",
            "9000,  0.9",
            "15000, 0.9"
    })
    @DisplayName("건너뛸 확률은 앞서 쓴 돈 ÷ 평균 일일예산이고, 최대 확률을 넘지 않는다")
    void skipRate(long today, double expectedRate) {
        assertSkipRate(spend(today, today), FIRST_DAY_MIDNIGHT, expectedRate);
    }

    @Test
    @DisplayName("오늘의 계획은 현재 시의 비중을 지난 분만큼만 더해 구한다")
    void plannedByMinute() {
        // 13시 30분: 10,000 × (44.80 + 5.63 × 0.5) ÷ 100.02 = 약 4,761원
        assertSkipRate(spend(6_761, 6_761), kst("2026-12-01T13:30:00"), 0.2);
        // 13시 정각: 10,000 × 44.80 ÷ 100.02 = 약 4,479원
        assertSkipRate(spend(6_479, 6_479), kst("2026-12-01T13:00:00"), 0.2);
    }

    @Test
    @DisplayName("비중의 합계가 100이 아니어도 실제 합계로 나눠 계획을 구한다")
    void plannedByWeightSum() {
        // 비중이 모두 1이면 12시에는 하루의 절반인 5,000원이 계획이다
        List<BigDecimal> equalWeights = Collections.nCopies(24, BigDecimal.ONE);

        assertSkipRate(equalWeights, spend(7_000, 7_000), kst("2026-12-01T12:00:00"), 0.2);
    }

    @Test
    @DisplayName("계획보다 덜 썼으면 건너뛰지 않는다")
    void behindPlan() {
        assertSkipRate(spend(1_000, 1_000), kst("2026-12-01T13:30:00"), 0);
    }

    // ===== 이번 달 앞서 쓴 돈 =====

    @Test
    @DisplayName("어제까지 평균보다 많이 썼으면 그만큼 확률에 더한다")
    void monthOver() {
        // 이틀 동안 24,000원: 4,000원 앞섬
        assertSkipRate(spend(0, 24_000), THIRD_DAY_MIDNIGHT, 0.4);
        // 오늘 쓴 2,000원과 합쳐 6,000원 앞섬
        assertSkipRate(spend(2_000, 26_000), THIRD_DAY_MIDNIGHT, 0.6);
    }

    @Test
    @DisplayName("하루 한도를 넘지 않았어도 평균보다 많이 쓴 날이 이어지면 속도를 늦춘다")
    void monthOverUnderDailyLimit() {
        // 이틀 동안 매일 19,000원
        assertSkipRate(spend(0, 38_000), THIRD_DAY_MIDNIGHT, 0.9);
    }

    @Test
    @DisplayName("많이 쓴 날이 있어도 적게 쓴 날로 메워졌으면 확률에 더하지 않는다")
    void monthOverOffset() {
        // 1,000원 쓴 날과 19,000원 쓴 날
        assertSkipRate(spend(0, 1_000 + 19_000), THIRD_DAY_MIDNIGHT, 0);
    }

    @Test
    @DisplayName("어제까지 덜 썼어도 오늘 앞서 쓴 돈에서 빼지 않는다")
    void monthUnderIsZero() {
        assertSkipRate(spend(2_000, 5_000 + 2_000), THIRD_DAY_MIDNIGHT, 0.2);
    }

    @Test
    @DisplayName("한국 시간 1일에는 이번 달 앞서 쓴 돈이 없다")
    void firstDay() {
        // UTC로는 아직 지난달 말일이다
        assertSkipRate(spend(2_000, 2_000), FIRST_DAY_MIDNIGHT, 0.2);
    }

    // ===== 후보 목록 =====

    @Test
    @DisplayName("후보마다 자기 쓴 돈으로 판단하고, 남은 후보의 순서를 지킨다")
    void filterEachCandidate() {
        // given
        AdvertisementCandidate limited = createCandidate(1L);
        AdvertisementCandidate throttled = createCandidate(2L);
        AdvertisementCandidate slightlyAhead = createCandidate(3L);
        AdvertisementCandidate notSpent = createCandidate(4L);

        Map<Long, AdvertisementSpend> spends = Map.of(
                1L, spend(20_000, 20_000),
                2L, spend(8_000, 8_000),
                3L, spend(2_000, 2_000),
                4L, spend(0, 0)
        );

        // when
        List<AdvertisementCandidate> result = pacer(HOURLY_WEIGHTS, 0.5).filter(
                List.of(limited, throttled, notSpent, slightlyAhead), spends, FIRST_DAY_MIDNIGHT
        );

        // then
        assertThat(result).containsExactly(notSpent, slightlyAhead);
    }

    // ===== 헬퍼 =====

    private void assertSkipRate(AdvertisementSpend spend, Instant now, double expectedRate) {
        assertSkipRate(HOURLY_WEIGHTS, spend, now, expectedRate);
    }

    // 난수가 확률보다 조금 작으면 빠지고, 조금 크면 남는지로 확률을 확인한다
    private void assertSkipRate(
            List<BigDecimal> hourlyWeights,
            AdvertisementSpend spend,
            Instant now,
            double expectedRate
    ) {
        double tolerance = 0.0005;

        if (expectedRate == 0) {
            assertThat(passes(hourlyWeights, spend, now, 0)).as("확률이 0이면 항상 남는다").isTrue();
            return;
        }

        assertThat(passes(hourlyWeights, spend, now, expectedRate - tolerance)).as("난수 < 확률").isFalse();
        assertThat(passes(hourlyWeights, spend, now, expectedRate + tolerance)).as("난수 > 확률").isTrue();
    }

    private boolean passes(AdvertisementSpend spend, Instant now, double random) {
        return passes(HOURLY_WEIGHTS, spend, now, random);
    }

    private boolean passes(List<BigDecimal> hourlyWeights, AdvertisementSpend spend, Instant now, double random) {
        return !pacer(hourlyWeights, random)
                .filter(List.of(createCandidate(1L)), Map.of(1L, spend), now)
                .isEmpty();
    }

    private BudgetPacer pacer(List<BigDecimal> hourlyWeights, double random) {
        return new BudgetPacer(
                new BiddingPacingProperties(
                        ZoneId.of("Asia/Seoul"),
                        new BigDecimal("2"),
                        new BigDecimal("30.4"),
                        new BigDecimal("0.9"),
                        hourlyWeights
                ),
                fixedRandom(random)
        );
    }

    private static RandomGenerator fixedRandom(double value) {
        return new RandomGenerator() {
            @Override
            public long nextLong() {
                throw new UnsupportedOperationException();
            }

            @Override
            public double nextDouble() {
                return value;
            }
        };
    }

    private static Instant kst(String localDateTime) {
        return OffsetDateTime.parse(localDateTime + "+09:00").toInstant();
    }

    private static AdvertisementSpend spend(long today, long thisMonth) {
        return new AdvertisementSpend(BigDecimal.valueOf(today), BigDecimal.valueOf(thisMonth));
    }

    private static AdvertisementCandidate createCandidate(Long advertisementId) {
        return new AdvertisementCandidate(
                advertisementId,
                1L,
                "테스트 광고 " + advertisementId,
                BigDecimal.valueOf(1_000_000),
                BigDecimal.valueOf(1_000),
                BigDecimal.valueOf(10_000),
                "ACTIVE",
                "SIGN_UP",
                Instant.parse("2026-11-30T00:00:00Z"),
                Instant.parse("2026-11-01T00:00:00Z"),
                Instant.parse("2026-12-31T00:00:00Z"),
                "https://shop.example.com/product/" + advertisementId,
                new TreeSet<>(List.of("GENERAL")),
                BigDecimal.valueOf(BUDGET),
                List.of()
        );
    }
}
