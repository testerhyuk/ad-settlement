package io.github.hyuk.adsettlement.bidding.implement;

import io.github.hyuk.adsettlement.bidding.business.model.AdvertisementCandidate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.SortedSet;
import java.util.TreeSet;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("차단 도메인 제외 테스트")
class BlockedDomainFilterTest {
    private static final SortedSet<String> BLOCKED_DOMAINS =
            new TreeSet<>(List.of("blocked.net", "competitor.com"));

    private final BlockedDomainFilter blockedDomainFilter = new BlockedDomainFilter();

    @ParameterizedTest
    @ValueSource(strings = {
            "https://competitor.com/sale",
            "https://shop.competitor.com/sale",
            "https://Shop.Competitor.com/sale",
            "https://blocked.net"
    })
    @DisplayName("차단 도메인과 같거나 하위 도메인이면 제외한다")
    void blocked(String landingUrl) {
        assertThat(filter(landingUrl)).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "https://notcompetitor.com",
            "https://competitor.com.example.org",
            "https://example.com/?from=competitor.com"
    })
    @DisplayName("이름만 비슷하거나 주소의 다른 곳에 들어 있으면 통과한다")
    void notBlocked(String landingUrl) {
        assertThat(filter(landingUrl)).hasSize(1);
    }

    @ParameterizedTest
    @ValueSource(strings = {"shop.example.com/sale", "https://exa mple.com"})
    @DisplayName("호스트를 읽을 수 없으면 제외한다")
    void unreadableHost(String landingUrl) {
        assertThat(filter(landingUrl)).isEmpty();
    }

    @Test
    @DisplayName("차단된 광고만 빠지고 나머지는 순서대로 남는다")
    void keepsOthers() {
        // given
        List<AdvertisementCandidate> candidates = List.of(
                createCandidate(1L, "https://a.com"),
                createCandidate(2L, "https://competitor.com"),
                createCandidate(3L, "https://b.com")
        );

        // when & then
        assertThat(blockedDomainFilter.filteringBlockedDomain(candidates, BLOCKED_DOMAINS))
                .extracting(AdvertisementCandidate::advertisementId)
                .containsExactly(1L, 3L);
    }

    private List<AdvertisementCandidate> filter(String landingUrl) {
        return blockedDomainFilter.filteringBlockedDomain(
                List.of(createCandidate(1L, landingUrl)),
                BLOCKED_DOMAINS
        );
    }

    private AdvertisementCandidate createCandidate(Long advertisementId, String landingUrl) {
        return new AdvertisementCandidate(
                advertisementId,
                1L,
                "테스트 광고",
                BigDecimal.valueOf(100_000),
                BigDecimal.valueOf(1_000),
                BigDecimal.valueOf(10_000),
                "ACTIVE",
                "SIGN_UP",
                Instant.parse("2026-11-01T00:00:00Z"),
                Instant.parse("2026-11-01T00:00:00Z"),
                Instant.parse("2026-12-31T00:00:00Z"),
                landingUrl,
                new TreeSet<>(List.of("GENERAL")),
                BigDecimal.valueOf(50_000),
                List.of()
        );
    }
}
