package io.github.hyuk.adsettlement.bidding.persistence;

import io.github.hyuk.adsettlement.bidding.business.properties.BiddingFrequencyProperties;
import io.github.hyuk.adsettlement.bidding.implement.AdSelectionReader;
import io.github.hyuk.adsettlement.bidding.support.BiddingTestApplicationConfig;
import io.github.hyuk.adsettlement.bidding.support.PostgresTestContainerConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.test.context.ContextConfiguration;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest(properties = {
        "spring.jpa.hibernate.ddl-auto=none",
        "spring.sql.init.mode=always",
        "spring.flyway.enabled=false"
})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ContextConfiguration(classes = BiddingTestApplicationConfig.class)
@DisplayName("빈도 제한 조회 테스트")
class AdSelectionFrequencyTest extends PostgresTestContainerConfig {
    private static final UUID VISITOR_ID = UUID.randomUUID();
    private static final Instant NOW = Instant.parse("2026-12-23T04:30:00Z");

    @Autowired
    private AdSelectionRepository adSelectionRepository;

    private AdSelectionReader adSelectionReader;

    @BeforeEach
    void setUp() {
        adSelectionReader = new AdSelectionReader(
                adSelectionRepository,
                new BiddingFrequencyProperties(3, Duration.ofHours(24))
        );
    }

    @Test
    @DisplayName("24시간 안에 3번 뽑힌 광고만 나오고, 2번 뽑힌 광고는 나오지 않는다")
    void maxCount() {
        // given
        select(10L, VISITOR_ID, Duration.ofHours(1), Duration.ofHours(2), Duration.ofHours(23));
        select(20L, VISITOR_ID, Duration.ofHours(1), Duration.ofHours(2));

        // when & then
        assertThat(adSelectionReader.findExcludedAdvertisementIds(VISITOR_ID, NOW)).containsExactly(10L);
    }

    @Test
    @DisplayName("24시간이 지난 기록은 세지 않는다")
    void window() {
        // given
        select(10L, VISITOR_ID, Duration.ofHours(1), Duration.ofHours(2), Duration.ofHours(25));

        // when & then
        assertThat(adSelectionReader.findExcludedAdvertisementIds(VISITOR_ID, NOW)).isEmpty();
    }

    @Test
    @DisplayName("다른 방문자나 visitorId가 없는 기록은 세지 않는다")
    void otherVisitor() {
        // given
        select(10L, VISITOR_ID, Duration.ofHours(1), Duration.ofHours(2));
        select(10L, UUID.randomUUID(), Duration.ofHours(1));
        select(10L, null, Duration.ofHours(1));

        // when & then
        assertThat(adSelectionReader.findExcludedAdvertisementIds(VISITOR_ID, NOW)).isEmpty();
    }

    // NOW보다 agos만큼 전에 뽑힌 기록을 하나씩 저장한다
    private void select(Long advertisementId, UUID visitorId, Duration... agos) {
        for (Duration ago : agos) {
            adSelectionRepository.save(AdSelection.create(
                    advertisementId, 1L, 10L, "SIGN_UP",
                    BigDecimal.valueOf(1000), BigDecimal.valueOf(10000),
                    new BigDecimal("0.08"), BigDecimal.valueOf(1800),
                    NOW.minus(ago), NOW.plus(Duration.ofDays(1)),
                    "https://shop.example.com", visitorId, 1L
            ));
        }
    }
}
