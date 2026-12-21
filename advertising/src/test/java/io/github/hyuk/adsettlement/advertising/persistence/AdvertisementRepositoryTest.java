package io.github.hyuk.adsettlement.advertising.persistence;

import io.github.hyuk.adsettlement.advertising.persistence.enums.AdvertisementCategory;
import io.github.hyuk.adsettlement.advertising.persistence.enums.AdvertisementStatus;
import io.github.hyuk.adsettlement.advertising.persistence.enums.AdvertisementTopic;
import io.github.hyuk.adsettlement.advertising.persistence.enums.AdvertisementType;
import io.github.hyuk.adsettlement.advertising.persistence.enums.AdvertiserStatus;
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
class AdvertisementRepositoryTest extends PostgresTestContainerConfig {

    @Autowired
    private AdvertisementRepository advertisementRepository;

    @Autowired
    private AdvertiserRepository advertiserRepository;

    @Autowired
    private TestEntityManager entityManager;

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
                        advertiser.getAdvertiserId(),
                        "비활성 광고",
                        new BigDecimal("1000.00"),
                        new BigDecimal("1000.00"),
                        new BigDecimal("1000.00"),
                        new BigDecimal("100.00"),
                        AdvertisementStatus.PAUSED,
                        AdvertisementType.PURCHASE,
                        now.minusSeconds(3600),
                        now.plusSeconds(3600),
                        "https://example.com",
                        new TreeSet<>(List.of(AdvertisementTopic.GENERAL)),
                        new TreeSet<>()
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
                        advertiser.getAdvertiserId(),
                        "기간 만료 광고",
                        new BigDecimal("1000.00"),
                        new BigDecimal("1000.00"),
                        new BigDecimal("1000.00"),
                        new BigDecimal("100.00"),
                        AdvertisementStatus.ACTIVE,
                        AdvertisementType.PURCHASE,
                        now.minusSeconds(7200),
                        now.minusSeconds(3600),
                        "https://example.com",
                        new TreeSet<>(List.of(AdvertisementTopic.GENERAL)),
                        new TreeSet<>()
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
                        advertiser.getAdvertiserId(),
                        "집행 예정 광고",
                        new BigDecimal("1000.00"),
                        new BigDecimal("1000.00"),
                        new BigDecimal("1000.00"),
                        new BigDecimal("100.00"),
                        AdvertisementStatus.ACTIVE,
                        AdvertisementType.PURCHASE,
                        now.plusSeconds(3600),
                        now.plusSeconds(7200),
                        "https://example.com",
                        new TreeSet<>(List.of(AdvertisementTopic.GENERAL)),
                        new TreeSet<>()
                )
        );

        // when
        List<Advertisement> candidates =
                advertisementRepository.findCandidates(now, PURCHASE_MAX_BILLING_COUNT);

        // then
        assertThat(candidates).isEmpty();
    }

    // ===== 예산 복구 / 차감 =====

    @Test
    @DisplayName("예산 복구 시 복구 금액만큼 예산이 늘어난다")
    void restoreBudget() {
        // given
        Long advertisementId = saveWithBudget("복구 광고", "1000.500");

        // when
        int updatedCount = advertisementRepository.restoreBudget(advertisementId, new BigDecimal("250.125"));

        // then
        assertThat(updatedCount).isEqualTo(1);
        assertThat(findBudget(advertisementId)).isEqualByComparingTo("1250.625");
    }

    @Test
    @DisplayName("마이너스 예산도 복구 금액만큼 늘어난다")
    void restoreBudget_negativeBudget() {
        // given
        Long advertisementId = saveWithBudget("마이너스 광고", "-100.000");

        // when
        advertisementRepository.restoreBudget(advertisementId, new BigDecimal("250"));

        // then
        assertThat(findBudget(advertisementId)).isEqualByComparingTo("150");
    }

    @Test
    @DisplayName("예산 복구 시 다른 광고의 예산은 바뀌지 않는다")
    void restoreBudget_onlyTargetAdvertisement() {
        // given
        Long targetId = saveWithBudget("대상 광고", "1000");
        Long otherId = saveWithBudget("다른 광고", "1000");

        // when
        advertisementRepository.restoreBudget(targetId, new BigDecimal("250"));

        // then
        assertThat(findBudget(targetId)).isEqualByComparingTo("1250");
        assertThat(findBudget(otherId)).isEqualByComparingTo("1000");
    }

    @Test
    @DisplayName("존재하지 않는 광고의 예산을 복구하면 0을 반환한다")
    void restoreBudget_notFound() {
        // when
        int updatedCount = advertisementRepository.restoreBudget(-1L, new BigDecimal("250"));

        // then
        assertThat(updatedCount).isZero();
    }

    @Test
    @DisplayName("예산보다 큰 금액을 차감하면 예산이 마이너스가 된다")
    void deductBudget_allowsNegativeBudget() {
        // given
        Long advertisementId = saveWithBudget("차감 광고", "100");

        // when
        int updatedCount = advertisementRepository.deductBudget(advertisementId, new BigDecimal("250"));

        // then
        assertThat(updatedCount).isEqualTo(1);
        assertThat(findBudget(advertisementId)).isEqualByComparingTo("-150");
    }

    @Test
    @DisplayName("노출 과금 후 CPA 선차감분을 복구하면 CPM 금액만 차감된 상태가 된다")
    void deductAndRestoreBudget() {
        // given
        Long advertisementId = saveWithBudget("선차감 광고", "1000");

        // when
        // CPM 1.501원 + CPA 선차감 250원을 차감한 뒤, CPA 선차감분만 복구한다
        advertisementRepository.deductBudget(advertisementId, new BigDecimal("251.501"));
        advertisementRepository.restoreBudget(advertisementId, new BigDecimal("250.000"));

        // then
        assertThat(findBudget(advertisementId)).isEqualByComparingTo("998.499");
    }

    // ===== 광고주 ID 참조 / 카테고리 =====

    @Test
    @DisplayName("광고주 ID와 광고 이름으로 중복 여부를 확인한다")
    void existsByAdvertiserIdAndAdvertisementName() {
        // given
        saveWithBudget("중복 확인 광고", "1000");

        // when & then
        assertThat(advertisementRepository.existsByAdvertiserIdAndAdvertisementName(
                advertiser.getAdvertiserId(), "중복 확인 광고")).isTrue();
        assertThat(advertisementRepository.existsByAdvertiserIdAndAdvertisementName(
                advertiser.getAdvertiserId(), "없는 광고")).isFalse();
    }

    @Test
    @DisplayName("광고주 ID로 그 광고주의 광고만 조회한다")
    void findAllByAdvertiserId() {
        // given
        Advertiser otherAdvertiser = advertiserRepository.save(
                Advertiser.create("다른 광고주", "0987654321")
        );

        saveWithBudget("내 광고 1", "1000");
        saveWithBudget("내 광고 2", "1000");
        advertisementRepository.save(
                Advertisement.create(
                        otherAdvertiser.getAdvertiserId(),
                        "다른 광고주의 광고",
                        new BigDecimal("1000"),
                        new BigDecimal("1000"),
                        new BigDecimal("1000"),
                        new BigDecimal("100.00"),
                        AdvertisementStatus.ACTIVE,
                        AdvertisementType.SIGN_UP,
                        now.minusSeconds(3600),
                        now.plusSeconds(3600),
                        "https://example.com",
                        new TreeSet<>(List.of(AdvertisementTopic.GENERAL)),
                        new TreeSet<>()
                )
        );

        // when
        List<Advertisement> advertisements =
                advertisementRepository.findAllByAdvertiserId(advertiser.getAdvertiserId());

        // then
        assertThat(advertisements)
                .extracting(Advertisement::getAdvertisementName)
                .containsExactlyInAnyOrder("내 광고 1", "내 광고 2");
    }

    @Test
    @DisplayName("카테고리 여러 개를 배열 컬럼에 저장하고 그대로 읽어 온다")
    void saveCategories() {
        // given
        Long advertisementId = advertisementRepository.save(
                Advertisement.create(
                        advertiser.getAdvertiserId(),
                        "카테고리 광고",
                        new BigDecimal("1000"),
                        new BigDecimal("1000"),
                        new BigDecimal("1000"),
                        new BigDecimal("100.00"),
                        AdvertisementStatus.ACTIVE,
                        AdvertisementType.SIGN_UP,
                        now.minusSeconds(3600),
                        now.plusSeconds(3600),
                        "https://example.com",
                        new TreeSet<>(List.of(AdvertisementTopic.GENERAL)),
                        new TreeSet<>(List.of(AdvertisementCategory.WEIGHT_LOSS, AdvertisementCategory.COSMETIC_PROCEDURES))
                )
        ).getAdvertisementId();

        entityManager.flush();
        entityManager.clear();

        // when
        Advertisement found = advertisementRepository.findById(advertisementId).orElseThrow();

        // then
        assertThat(found.getCategories())
                .containsExactly(AdvertisementCategory.WEIGHT_LOSS, AdvertisementCategory.COSMETIC_PROCEDURES);
    }

    @Test
    @DisplayName("카테고리가 없는 광고는 빈 배열로 저장된다")
    void saveEmptyCategories() {
        // given
        Long advertisementId = saveWithBudget("일반 광고", "1000");

        entityManager.flush();
        entityManager.clear();

        // when
        Advertisement found = advertisementRepository.findById(advertisementId).orElseThrow();

        // then
        assertThat(found.getCategories()).isEmpty();
    }

    @Test
    @DisplayName("주제와 평균 일일예산을 저장하고 그대로 읽어 온다")
    void saveTopicsAndAverageDailyBudget() {
        // given
        Long advertisementId = saveWithBudget("주제 광고", "2000");

        entityManager.flush();
        entityManager.clear();

        // when
        Advertisement found = advertisementRepository.findById(advertisementId).orElseThrow();

        // then
        assertThat(found.getTopics()).containsExactly(AdvertisementTopic.GENERAL);
        assertThat(found.getAverageDailyBudget()).isEqualByComparingTo("1000");
    }

    // ===== 광고 중지, 해제, 재개 / 광고주 차단 =====

    @Test
    @DisplayName("광고를 중지하면 후보에서 빠지고, 해제하면 PAUSED, 재개하면 다시 후보가 된다")
    void banUnbanResume() {
        // given
        Long advertisementId = saveWithBudget("중지할 광고", "1000");

        // when & then: 중지
        assertThat(advertisementRepository.ban(advertisementId)).isEqualTo(1);
        assertThat(findStatus(advertisementId)).isEqualTo(AdvertisementStatus.BANNED);
        assertThat(advertisementRepository.findCandidates(now, PURCHASE_MAX_BILLING_COUNT)).isEmpty();

        // when & then: 해제
        assertThat(advertisementRepository.unban(advertisementId)).isEqualTo(1);
        assertThat(findStatus(advertisementId)).isEqualTo(AdvertisementStatus.PAUSED);
        assertThat(advertisementRepository.findCandidates(now, PURCHASE_MAX_BILLING_COUNT)).isEmpty();

        // when & then: 재개
        assertThat(advertisementRepository.resume(advertisementId)).isEqualTo(1);
        assertThat(findStatus(advertisementId)).isEqualTo(AdvertisementStatus.ACTIVE);
        assertThat(advertisementRepository.findCandidates(now, PURCHASE_MAX_BILLING_COUNT)).hasSize(1);
    }

    @Test
    @DisplayName("BANNED 광고는 재개되지 않고, 과금 실패 정지로 덮어써지지도 않는다")
    void bannedIsNotOverwritten() {
        // given
        Long advertisementId = saveWithBudget("중지된 광고", "1000");
        advertisementRepository.ban(advertisementId);

        // when & then
        assertThat(advertisementRepository.resume(advertisementId)).isZero();
        assertThat(advertisementRepository.suspend(advertisementId)).isZero();
        assertThat(findStatus(advertisementId)).isEqualTo(AdvertisementStatus.BANNED);
    }

    @Test
    @DisplayName("SUSPENDED 광고는 중지 해제나 재개로 풀리지 않는다")
    void suspendedIsNotReleased() {
        // given
        Long advertisementId = saveWithBudget("과금 실패 광고", "1000");
        advertisementRepository.suspend(advertisementId);

        // when & then
        assertThat(advertisementRepository.unban(advertisementId)).isZero();
        assertThat(advertisementRepository.resume(advertisementId)).isZero();
        assertThat(findStatus(advertisementId)).isEqualTo(AdvertisementStatus.SUSPENDED);
    }

    @Test
    @DisplayName("광고주는 ACTIVE로 등록되고, 차단과 해제가 DB에 저장된다")
    void blockAndUnblockAdvertiser() {
        // given
        assertThat(findAdvertiser().getStatus()).isEqualTo(AdvertiserStatus.ACTIVE);

        // when & then: 차단
        findAdvertiser().block();
        assertThat(findAdvertiser().getStatus()).isEqualTo(AdvertiserStatus.BLOCKED);

        // when & then: 해제
        findAdvertiser().unblock();
        assertThat(findAdvertiser().getStatus()).isEqualTo(AdvertiserStatus.ACTIVE);
    }

    private Advertiser findAdvertiser() {
        entityManager.flush();
        entityManager.clear();

        return advertiserRepository.findById(advertiser.getAdvertiserId()).orElseThrow();
    }

    private AdvertisementStatus findStatus(Long advertisementId) {
        entityManager.flush();
        entityManager.clear();

        return advertisementRepository.findById(advertisementId).orElseThrow().getStatus();
    }

    private Long saveWithBudget(String name, String budget) {
        return advertisementRepository.save(
                createAdvertisement(name, budget, "1000", AdvertisementType.SIGN_UP)
        ).getAdvertisementId();
    }

    // UPDATE 쿼리는 영속성 컨텍스트에 반영되지 않으므로, 비우고 DB에서 다시 읽는다
    private BigDecimal findBudget(Long advertisementId) {
        entityManager.flush();
        entityManager.clear();

        return advertisementRepository.findById(advertisementId)
                .orElseThrow()
                .getBudgetAmount();
    }

    private Advertisement createAdvertisement(
            String name,
            String budget,
            String impressionPrice,
            AdvertisementType type
    ) {
        return Advertisement.create(
                advertiser.getAdvertiserId(),
                name,
                new BigDecimal(budget),
                new BigDecimal("1000"),
                new BigDecimal(impressionPrice),
                new BigDecimal("100.00"),
                AdvertisementStatus.ACTIVE,
                type,
                now.minusSeconds(3600),
                now.plusSeconds(3600),
                "https://example.com",
                new TreeSet<>(List.of(AdvertisementTopic.GENERAL)),
                new TreeSet<>()
        );
    }
}