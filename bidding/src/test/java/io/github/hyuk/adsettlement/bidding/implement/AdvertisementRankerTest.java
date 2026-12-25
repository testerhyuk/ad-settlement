package io.github.hyuk.adsettlement.bidding.implement;

import io.github.hyuk.adsettlement.bidding.business.model.AdvertisementCandidate;
import io.github.hyuk.adsettlement.bidding.business.model.AdvertisementRankingResult;
import io.github.hyuk.adsettlement.bidding.business.properties.BiddingRankingProperties;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.SortedSet;
import java.util.TreeSet;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("광고 랭킹 테스트")
class AdvertisementRankerTest {
    // application.yml과 같은 값
    private final AdvertisementRanker advertisementRanker = new AdvertisementRanker(
            new BiddingRankingProperties(
                    new BigDecimal("0.08"), // SIGN_UP, LEAD
                    new BigDecimal("0.04"), // PURCHASE
                    new BigDecimal("1.3")   // 주제가 맞을 때
            )
    );

    @ParameterizedTest
    @CsvSource({
            "SIGN_UP,  0.08, 1800",
            "LEAD,     0.08, 1800",
            "PURCHASE, 0.04, 1400"
    })
    @DisplayName("eCPM은 노출 단가 + 전환 단가 × 타입별 예상 전환 수다")
    void calculateEcpm(String type, BigDecimal expectedConversions, BigDecimal expectedEcpm) {
        // when
        AdvertisementRankingResult result = rankOne(
                createCandidate(1L, 1_000, 10_000, type, "FOOD"), topics("SPORTS")
        );

        // then
        assertThat(result.expectedConversionsPerThousandImpressions()).isEqualByComparingTo(expectedConversions);
        assertThat(result.expectedEcpm()).isEqualByComparingTo(expectedEcpm);
    }

    @Test
    @DisplayName("eCPM이 가장 높은 광고를 선정한다")
    void selectHighestEcpm() {
        // given: 1,800 / 2,300 / 1,900
        List<AdvertisementCandidate> candidates = List.of(
                createCandidate(1L, 1_000, 10_000, "SIGN_UP", "FOOD"),
                createCandidate(2L, 1_500, 20_000, "PURCHASE", "FOOD"),
                createCandidate(3L, 1_100, 10_000, "LEAD", "FOOD")
        );

        // when & then
        assertThat(advertisementRanker.rankSystem(candidates, topics("SPORTS")))
                .get()
                .extracting(result -> result.candidate().advertisementId())
                .isEqualTo(2L);
    }

    @Test
    @DisplayName("주제가 맞으면 예상 전환 수가 1.3배가 되고, 2개가 겹쳐도 한 번만 곱한다")
    void topicMatched() {
        // when
        AdvertisementRankingResult one = rankOne(
                createCandidate(1L, 1_000, 5_000, "SIGN_UP", "SPORTS"), topics("SPORTS", "GAME")
        );
        AdvertisementRankingResult two = rankOne(
                createCandidate(1L, 1_000, 5_000, "SIGN_UP", "SPORTS", "GAME"), topics("SPORTS", "GAME")
        );

        // then: 0.08 × 1.3 = 0.104, 1,000 + 5,000 × 0.104 = 1,520
        assertThat(one.expectedConversionsPerThousandImpressions()).isEqualByComparingTo("0.104");
        assertThat(one.expectedEcpm()).isEqualByComparingTo("1520");
        assertThat(two.expectedEcpm()).isEqualByComparingTo("1520");
    }

    @Test
    @DisplayName("GENERAL끼리 겹친 것은 주제가 맞는 것으로 보지 않는다")
    void generalIsNotMatched() {
        // when
        AdvertisementRankingResult result = rankOne(
                createCandidate(1L, 1_000, 5_000, "SIGN_UP", "GENERAL"), topics("GENERAL")
        );

        // then
        assertThat(result.expectedConversionsPerThousandImpressions()).isEqualByComparingTo("0.08");
    }

    @Test
    @DisplayName("모르는 타입의 광고는 빼고 나머지로 순위를 정한다")
    void unknownType() {
        // given
        AdvertisementCandidate unknown = createCandidate(1L, 100_000, 10_000, "UNKNOWN", "FOOD");
        AdvertisementCandidate signUp = createCandidate(2L, 1_000, 10_000, "SIGN_UP", "FOOD");

        // when & then
        assertThat(advertisementRanker.rankSystem(List.of(unknown, signUp), topics("SPORTS")))
                .get()
                .extracting(result -> result.candidate().advertisementId())
                .isEqualTo(2L);
        assertThat(advertisementRanker.rankSystem(List.of(unknown), topics("SPORTS"))).isEmpty();
    }

    @Test
    @DisplayName("광고 후보가 없으면 빈 Optional을 반환한다")
    void empty() {
        assertThat(advertisementRanker.rankSystem(List.of(), topics("SPORTS"))).isEmpty();
    }

    private AdvertisementRankingResult rankOne(AdvertisementCandidate candidate, SortedSet<String> publisherTopics) {
        return advertisementRanker.rankSystem(List.of(candidate), publisherTopics).orElseThrow();
    }

    private SortedSet<String> topics(String... topics) {
        return new TreeSet<>(List.of(topics));
    }

    private AdvertisementCandidate createCandidate(
            Long advertisementId,
            long impressionPrice,
            long conversionPrice,
            String advertisementType,
            String... topics
    ) {
        return new AdvertisementCandidate(
                advertisementId,
                1L,
                "테스트 광고 " + advertisementId,
                BigDecimal.valueOf(100_000),
                BigDecimal.valueOf(impressionPrice),
                BigDecimal.valueOf(conversionPrice),
                "ACTIVE",
                advertisementType,
                Instant.parse("2026-11-30T00:00:00Z"),
                Instant.parse("2026-11-01T00:00:00Z"),
                Instant.parse("2026-12-31T00:00:00Z"),
                "https://shop.example.com/product/" + advertisementId,
                topics(topics),
                BigDecimal.valueOf(50_000),
                List.of()
        );
    }
}
