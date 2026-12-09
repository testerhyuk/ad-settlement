package io.github.hyuk.adsettlement.advertising.persistence;

import io.github.hyuk.adsettlement.advertising.persistence.enums.AdvertisementStatus;
import io.github.hyuk.adsettlement.advertising.persistence.enums.AdvertisementType;
import io.github.hyuk.adsettlement.advertising.support.AdvertisementTestApplicationConfig;
import io.github.hyuk.adsettlement.advertising.support.PostgresTestContainerConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.test.context.ContextConfiguration;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest(properties = {
        "spring.jpa.hibernate.ddl-auto=none",
        "spring.sql.init.mode=always",
        "spring.flyway.enabled=false"
})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ContextConfiguration(classes = AdvertisementTestApplicationConfig.class)
class AdvertisementRepositoryTest extends PostgresTestContainerConfig {

    @Autowired
    private AdvertisementRepository advertisementRepository;

    @Autowired
    private AdvertiserRepository advertiserRepository;

    private Advertiser advertiser;

    private final Instant now = Instant.parse("2026-12-04T00:00:00Z");

    // PURCHASE 최대 전환 과금 횟수 (application.yml의 billing.conversion.purchase-max-billing-count)
    private static final int PURCHASE_MAX_BILLING_COUNT = 5;

    @BeforeEach
    void setUp() {
        advertiser = advertiserRepository.save(
                Advertiser.create("테스트 광고주", "1234567890")
        );
    }

    @Test
    @DisplayName("최소 예산을 충족하는 PURCHASE 광고를 조회한다")
    void findCandidates_purchase_withSufficientBudget() {
        // given
        advertisementRepository.save(
                createAdvertisement(
                        "구매 광고",
                        "501.00",
                        "1000.00",
                        AdvertisementType.PURCHASE
                )
        );

        // 최소 예산: (1000 / 1000) + (100 * 5) = 501

        // when
        List<Advertisement> candidates =
                advertisementRepository.findCandidates(now, PURCHASE_MAX_BILLING_COUNT);

        // then
        assertThat(candidates)
                .extracting(Advertisement::getAdvertisementName)
                .containsExactly("구매 광고");
    }

    @Test
    @DisplayName("최소 예산에 미달하는 PURCHASE 광고는 조회하지 않는다")
    void findCandidates_purchase_withInsufficientBudget() {
        // given
        advertisementRepository.save(
                createAdvertisement(
                        "예산 부족 광고",
                        "500.99",
                        "1000.00",
                        AdvertisementType.PURCHASE
                )
        );

        // 최소 예산: 501

        // when
        List<Advertisement> candidates =
                advertisementRepository.findCandidates(now, PURCHASE_MAX_BILLING_COUNT);

        // then
        assertThat(candidates).isEmpty();
    }

    @Test
    @DisplayName("SIGN_UP 광고는 노출 단가와 전환 단가를 기준으로 최소 예산을 확인한다")
    void findCandidates_signUp() {
        // given
        advertisementRepository.save(
                createAdvertisement(
                        "회원가입 광고",
                        "101.00",
                        "1000.00",
                        AdvertisementType.SIGN_UP
                )
        );

        // 최소 예산: (1000 / 1000) + 100 = 101

        // when
        List<Advertisement> candidates =
                advertisementRepository.findCandidates(now, PURCHASE_MAX_BILLING_COUNT);

        // then
        assertThat(candidates)
                .extracting(Advertisement::getAdvertisementName)
                .containsExactly("회원가입 광고");
    }

    @Test
    @DisplayName("LEAD 광고도 노출 단가와 전환 단가를 기준으로 최소 예산을 확인한다")
    void findCandidates_lead() {
        // given
        advertisementRepository.save(
                createAdvertisement(
                        "리드 광고",
                        "100.99",
                        "1000.00",
                        AdvertisementType.LEAD
                )
        );

        // 최소 예산: (1000 / 1000) + 100 = 101

        // when
        List<Advertisement> candidates =
                advertisementRepository.findCandidates(now, PURCHASE_MAX_BILLING_COUNT);

        // then
        assertThat(candidates).isEmpty();
    }

    @Test
    @DisplayName("비활성 광고는 최소 예산을 충족해도 조회하지 않는다")
    void findCandidates_pausedAdvertisement() {
        // given
        advertisementRepository.save(
                Advertisement.create(
                        advertiser,
                        "비활성 광고",
                        new BigDecimal("1000.00"),
                        new BigDecimal("1000.00"),
                        new BigDecimal("100.00"),
                        AdvertisementStatus.PAUSED,
                        AdvertisementType.PURCHASE,
                        now.minusSeconds(3600),
                        now.plusSeconds(3600),
                        "https://example.com"
                )
        );

        // when
        List<Advertisement> candidates =
                advertisementRepository.findCandidates(now, PURCHASE_MAX_BILLING_COUNT);

        // then
        assertThat(candidates).isEmpty();
    }

    @Test
    @DisplayName("광고 집행 기간이 만료된 광고는 조회하지 않는다")
    void findCandidates_afterCampaignPeriod() {
        // given
        advertisementRepository.save(
                Advertisement.create(
                        advertiser,
                        "기간 만료 광고",
                        new BigDecimal("1000.00"),
                        new BigDecimal("1000.00"),
                        new BigDecimal("100.00"),
                        AdvertisementStatus.ACTIVE,
                        AdvertisementType.PURCHASE,
                        now.minusSeconds(7200),
                        now.minusSeconds(3600),
                        "https://example.com"
                )
        );

        // when
        List<Advertisement> candidates =
                advertisementRepository.findCandidates(now, PURCHASE_MAX_BILLING_COUNT);

        // then
        assertThat(candidates).isEmpty();
    }

    @Test
    @DisplayName("광고 집행 시작 전에는 조회하지 않는다")
    void findCandidates_beforeCampaignPeriod() {
        // given
        advertisementRepository.save(
                Advertisement.create(
                        advertiser,
                        "집행 예정 광고",
                        new BigDecimal("1000.00"),
                        new BigDecimal("1000.00"),
                        new BigDecimal("100.00"),
                        AdvertisementStatus.ACTIVE,
                        AdvertisementType.PURCHASE,
                        now.plusSeconds(3600),
                        now.plusSeconds(7200),
                        "https://example.com"
                )
        );

        // when
        List<Advertisement> candidates =
                advertisementRepository.findCandidates(now, PURCHASE_MAX_BILLING_COUNT);

        // then
        assertThat(candidates).isEmpty();
    }

    private Advertisement createAdvertisement(
            String name,
            String budget,
            String impressionPrice,
            AdvertisementType type
    ) {
        return Advertisement.create(
                advertiser,
                name,
                new BigDecimal(budget),
                new BigDecimal(impressionPrice),
                new BigDecimal("100.00"),
                AdvertisementStatus.ACTIVE,
                type,
                now.minusSeconds(3600),
                now.plusSeconds(3600),
                "https://example.com"
        );
    }
}