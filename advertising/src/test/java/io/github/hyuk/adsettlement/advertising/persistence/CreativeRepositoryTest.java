package io.github.hyuk.adsettlement.advertising.persistence;

import io.github.hyuk.adsettlement.advertising.persistence.enums.AdvertisementStatus;
import io.github.hyuk.adsettlement.advertising.persistence.enums.AdvertisementTopic;
import io.github.hyuk.adsettlement.advertising.persistence.enums.AdvertisementType;
import io.github.hyuk.adsettlement.advertising.persistence.enums.CreativeFormat;
import io.github.hyuk.adsettlement.advertising.persistence.enums.CreativeSize;
import io.github.hyuk.adsettlement.advertising.support.AdvertisementTestApplicationConfig;
import io.github.hyuk.adsettlement.advertising.support.PostgresTestContainerConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.test.context.ContextConfiguration;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.TreeSet;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest(properties = {
        "spring.jpa.hibernate.ddl-auto=none",
        "spring.sql.init.mode=always",
        "spring.flyway.enabled=false"
})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ContextConfiguration(classes = AdvertisementTestApplicationConfig.class)
class CreativeRepositoryTest extends PostgresTestContainerConfig {

    @Autowired
    private CreativeRepository creativeRepository;

    @Autowired
    private AdvertisementRepository advertisementRepository;

    @Autowired
    private AdvertiserRepository advertiserRepository;

    @Autowired
    private TestEntityManager entityManager;

    private Long advertiserId;

    private final Instant now = Instant.parse("2026-12-15T00:00:00Z");

    @BeforeEach
    void setUp() {
        advertiserId = advertiserRepository.save(
                Advertiser.create("테스트 광고주", "1234567890")
        ).getAdvertiserId();
    }

    @Test
    @DisplayName("소재를 저장하면 형식은 BANNER로 저장된다")
    void save() {
        // given
        Long advertisementId = saveAdvertisement("광고");

        Long creativeId = creativeRepository.save(
                Creative.create(advertisementId, CreativeSize.MEDIUM_RECTANGLE, "https://cdn.example.com/a.png")
        ).getCreativeId();

        entityManager.flush();
        entityManager.clear();

        // when
        Creative found = creativeRepository.findById(creativeId).orElseThrow();

        // then
        assertThat(found.getAdvertisementId()).isEqualTo(advertisementId);
        assertThat(found.getFormat()).isEqualTo(CreativeFormat.BANNER);
        assertThat(found.getSize()).isEqualTo(CreativeSize.MEDIUM_RECTANGLE);
        assertThat(found.getImageUrl()).isEqualTo("https://cdn.example.com/a.png");
    }

    @Test
    @DisplayName("광고 ID로 그 광고의 소재만 조회하고, 같은 크기 소재도 여러 개 저장된다")
    void findAllByAdvertisementId() {
        // given
        Long targetId = saveAdvertisement("대상 광고");
        Long otherId = saveAdvertisement("다른 광고");

        creativeRepository.save(Creative.create(targetId, CreativeSize.MEDIUM_RECTANGLE, "https://cdn.example.com/red.png"));
        creativeRepository.save(Creative.create(targetId, CreativeSize.MEDIUM_RECTANGLE, "https://cdn.example.com/blue.png"));
        creativeRepository.save(Creative.create(targetId, CreativeSize.LEADERBOARD, "https://cdn.example.com/wide.png"));
        creativeRepository.save(Creative.create(otherId, CreativeSize.MOBILE_BANNER, "https://cdn.example.com/other.png"));

        // when
        List<Creative> creatives = creativeRepository.findAllByAdvertisementId(targetId);

        // then
        assertThat(creatives)
                .extracting(Creative::getImageUrl)
                .containsExactlyInAnyOrder(
                        "https://cdn.example.com/red.png",
                        "https://cdn.example.com/blue.png",
                        "https://cdn.example.com/wide.png"
                );
    }

    @Test
    @DisplayName("소재가 없는 광고는 빈 목록을 반환한다")
    void findAllByAdvertisementIdEmpty() {
        // given
        Long advertisementId = saveAdvertisement("소재 없는 광고");

        // when & then
        assertThat(creativeRepository.findAllByAdvertisementId(advertisementId)).isEmpty();
    }

    @Test
    @DisplayName("여러 광고의 소재 중 형식과 크기가 맞는 것만 한 번에 조회한다")
    void findCandidatesByAdvertisementId() {
        // given
        Long firstId = saveAdvertisement("광고 1");
        Long secondId = saveAdvertisement("광고 2");
        Long otherId = saveAdvertisement("후보가 아닌 광고");

        creativeRepository.save(Creative.create(firstId, CreativeSize.LEADERBOARD, "https://cdn.example.com/1.png"));
        creativeRepository.save(Creative.create(firstId, CreativeSize.MOBILE_BANNER, "https://cdn.example.com/1-m.png"));
        creativeRepository.save(Creative.create(secondId, CreativeSize.LEADERBOARD, "https://cdn.example.com/2.png"));
        creativeRepository.save(Creative.create(otherId, CreativeSize.LEADERBOARD, "https://cdn.example.com/3.png"));

        // when
        List<Creative> creatives = creativeRepository.findCandidatesByAdvertisementId(
                List.of(firstId, secondId), List.of("BANNER"), List.of("LEADERBOARD")
        );

        // then
        assertThat(creatives)
                .extracting(Creative::getImageUrl)
                .containsExactlyInAnyOrder("https://cdn.example.com/1.png", "https://cdn.example.com/2.png");
    }

    private Long saveAdvertisement(String name) {
        return advertisementRepository.save(
                Advertisement.create(
                        advertiserId,
                        name,
                        new BigDecimal("1000"),
                        new BigDecimal("1000"),
                        new BigDecimal("1000"),
                        new BigDecimal("100"),
                        AdvertisementStatus.ACTIVE,
                        AdvertisementType.SIGN_UP,
                        now.minusSeconds(3600),
                        now.plusSeconds(3600),
                        "https://example.com",
                        new TreeSet<>(List.of(AdvertisementTopic.GENERAL)),
                        new TreeSet<>()
                )
        ).getAdvertisementId();
    }
}
