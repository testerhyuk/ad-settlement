package io.github.hyuk.adsettlement.bidding.implement;

import io.github.hyuk.adsettlement.bidding.business.model.AdvertisementCandidate;
import io.github.hyuk.adsettlement.bidding.business.model.AdvertisementRankingResult;
import io.github.hyuk.adsettlement.bidding.business.properties.BiddingRankingProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("광고 랭킹 테스트")
class AdvertisementRankerTest {

    private AdvertisementRanker advertisementRanker;

    @BeforeEach
    void setUp() {
        BiddingRankingProperties properties =
                new BiddingRankingProperties(
                        BigDecimal.valueOf(0.6), // 일반 광고
                        BigDecimal.valueOf(0.5)  // PURCHASE
                );

        advertisementRanker = new AdvertisementRanker(properties);
    }

    @Test
    @DisplayName("예상 eCPM이 가장 높은 광고를 선정하고 계산 결과를 반환한다")
    void rankSystemSuccess() {
        // given
        AdvertisementCandidate advertisementA =
                createCandidate(1L, 110, 1000, "PURCHASE");

        AdvertisementCandidate advertisementB =
                createCandidate(2L, 100, 20000, "SIGN_UP");

        AdvertisementCandidate advertisementC =
                createCandidate(3L, 99, 1000, "LEAD");

        List<AdvertisementCandidate> candidates =
                List.of(advertisementA, advertisementB, advertisementC);

        // when
        Optional<AdvertisementRankingResult> result =
                advertisementRanker.rankSystem(candidates);

        // then
        assertTrue(result.isPresent());

        AdvertisementRankingResult rankingResult = result.get();

        assertEquals(2L, rankingResult.candidate().advertisementId());
        assertEquals(
                BigDecimal.valueOf(0.6),
                rankingResult.expectedConversionsPerThousandImpressions()
        );
        assertEquals(
                0,
                BigDecimal.valueOf(112000)
                        .compareTo(rankingResult.expectedEcpm())
        );
    }

    @Test
    @DisplayName("광고 후보가 없으면 빈 Optional을 반환한다")
    void rankSystemEmpty() {
        // given
        List<AdvertisementCandidate> candidates = List.of();

        // when
        Optional<AdvertisementRankingResult> result =
                advertisementRanker.rankSystem(candidates);

        // then
        assertTrue(result.isEmpty());
    }

    @Test
    @DisplayName("PURCHASE보다 SIGN_UP의 예상 eCPM이 높으면 SIGN_UP을 선정한다")
    void rankSystemWithSignUp() {
        // given
        AdvertisementCandidate purchase =
                createCandidate(1L, 100, 20000, "PURCHASE");

        AdvertisementCandidate signUp =
                createCandidate(2L, 100, 20000, "SIGN_UP");

        // when
        Optional<AdvertisementRankingResult> result =
                advertisementRanker.rankSystem(
                        List.of(purchase, signUp)
                );

        // then
        assertTrue(result.isPresent());

        AdvertisementRankingResult rankingResult = result.get();

        assertEquals(2L, rankingResult.candidate().advertisementId());
        assertEquals(
                BigDecimal.valueOf(0.6),
                rankingResult.expectedConversionsPerThousandImpressions()
        );
        assertEquals(
                0,
                BigDecimal.valueOf(112000)
                        .compareTo(rankingResult.expectedEcpm())
        );
    }

    @Test
    @DisplayName("PURCHASE보다 LEAD의 예상 eCPM이 높으면 LEAD를 선정한다")
    void rankSystemWithLead() {
        // given
        AdvertisementCandidate purchase =
                createCandidate(1L, 100, 20000, "PURCHASE");

        AdvertisementCandidate lead =
                createCandidate(3L, 100, 20000, "LEAD");

        // when
        Optional<AdvertisementRankingResult> result =
                advertisementRanker.rankSystem(
                        List.of(purchase, lead)
                );

        // then
        assertTrue(result.isPresent());

        AdvertisementRankingResult rankingResult = result.get();

        assertEquals(3L, rankingResult.candidate().advertisementId());
        assertEquals(
                BigDecimal.valueOf(0.6),
                rankingResult.expectedConversionsPerThousandImpressions()
        );
        assertEquals(
                0,
                BigDecimal.valueOf(112000)
                        .compareTo(rankingResult.expectedEcpm())
        );
    }

    private AdvertisementCandidate createCandidate(
            Long advertisementId,
            long impressionPrice,
            long conversionPrice,
            String advertisementType
    ) {
        return new AdvertisementCandidate(
                advertisementId,
                1L,
                "테스트 광고 " + advertisementId,
                BigDecimal.valueOf(100000),
                BigDecimal.valueOf(impressionPrice),
                BigDecimal.valueOf(conversionPrice),
                "ACTIVE",
                advertisementType,
                Instant.parse("2026-11-30T00:00:00Z"),
                Instant.parse("2026-11-01T00:00:00Z"),
                Instant.parse("2026-12-31T00:00:00Z"),
                "https://shop.example.com/product/" + advertisementId
        );
    }
}