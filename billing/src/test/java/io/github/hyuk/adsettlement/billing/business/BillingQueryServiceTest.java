package io.github.hyuk.adsettlement.billing.business;

import io.github.hyuk.adsettlement.billing.business.model.AdvertisementSpend;
import io.github.hyuk.adsettlement.billing.support.BillingIntegrationTestSupport;
import io.github.hyuk.adsettlement.billing.support.BillingTestApplicationConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 광고별로 쓴 돈 조회 테스트
 * - 시각은 한국 시간(+09:00)으로 적는다
 */
@SpringBootTest(
        classes = BillingTestApplicationConfig.class,
        properties = {
                "spring.jpa.hibernate.ddl-auto=none",
                "spring.sql.init.mode=always",
                "spring.flyway.enabled=false",
                "billing.reservation.expiration-duration=1",
                "billing.reservation.safety-multiplier=10",
                "billing.conversion.purchase-max-billing-count=5"
        }
)
class BillingQueryServiceTest extends BillingIntegrationTestSupport {

    private static final Long AD_A = 100L;
    private static final Long AD_B = 200L;

    private static final Instant NOW = kst("2026-12-23T13:30:00");

    @Autowired
    private BillingQueryService billingQueryService;

    @Test
    void 오늘과_이번_달에_쓴_돈을_CPM과_CPA_모두_더해_구한다() {

        // given
        insertCpm(AD_A, "1.5", kst("2026-12-23T09:00:00"));
        insertCpa(AD_A, "10000", kst("2026-12-23T10:00:00"));
        insertCpm(AD_A, "2.5", kst("2026-12-10T10:00:00"));
        insertCpa(AD_A, "3000", kst("2026-12-10T11:00:00"));

        // when
        Map<Long, AdvertisementSpend> spends = getSpends(List.of(AD_A), NOW);

        // then
        assertSpend(spends.get(AD_A), "10001.5", "13004");
    }

    @Test
    void 오늘은_한국_시간_0시부터다() {

        // given
        insertCpm(AD_A, "1", kst("2026-12-22T23:59:59"));
        insertCpm(AD_A, "10", kst("2026-12-23T00:00:00"));

        // when
        Map<Long, AdvertisementSpend> spends = getSpends(List.of(AD_A), NOW);

        // then
        assertSpend(spends.get(AD_A), "10", "11");
    }

    @Test
    void 이번_달은_한국_시간_1일_0시부터다() {

        // given
        insertCpm(AD_A, "1", kst("2026-11-30T23:59:59"));
        insertCpm(AD_A, "10", kst("2026-12-01T00:00:00"));

        // when
        Map<Long, AdvertisementSpend> spends = getSpends(List.of(AD_A), NOW);

        // then
        assertSpend(spends.get(AD_A), "0", "10");
    }

    @Test
    void 매월_1일에는_지난달_과금이_들어가지_않는다() {

        // given
        // UTC로는 아직 지난달인 시각
        Instant firstDay = kst("2026-12-01T00:30:00");

        insertCpm(AD_A, "100", kst("2026-11-30T20:00:00"));
        insertCpm(AD_A, "5", kst("2026-12-01T00:10:00"));

        // when
        Map<Long, AdvertisementSpend> spends = getSpends(List.of(AD_A), firstDay);

        // then
        assertSpend(spends.get(AD_A), "5", "5");
    }

    @Test
    void 광고별로_나누고_요청하지_않은_광고와_과금이_없는_광고는_결과에_없다() {

        // given
        Long notRequested = 300L;
        Long withoutBilling = 400L;

        insertCpm(AD_A, "1", kst("2026-12-23T09:00:00"));
        insertCpm(AD_B, "20", kst("2026-12-23T09:00:00"));
        insertCpm(AD_B, "300", kst("2026-12-05T09:00:00"));
        insertCpm(notRequested, "4000", kst("2026-12-23T09:00:00"));

        // when
        Map<Long, AdvertisementSpend> spends = getSpends(List.of(AD_A, AD_B, withoutBilling), NOW);

        // then
        assertEquals(2, spends.size());
        assertSpend(spends.get(AD_A), "1", "1");
        assertSpend(spends.get(AD_B), "20", "320");
    }

    @Test
    void 선차감한_예약은_쓴_돈으로_세지_않는다() {

        // given
        TestFixture fixture = createFixture(1);
        billingService.deductCpm(fixture.impressions().getFirst().impressionId());

        // when
        Map<Long, AdvertisementSpend> spends = getSpends(List.of(fixture.advertisementId()), Instant.now());

        // then
        assertTrue(cpaReservationRepository.count() > 0);
        assertSpend(spends.get(fixture.advertisementId()), "1.5", "1.5");
    }

    // ===== 헬퍼 =====

    private static Instant kst(String localDateTime) {
        return OffsetDateTime.parse(localDateTime + "+09:00").toInstant();
    }

    private Map<Long, AdvertisementSpend> getSpends(List<Long> advertisementIds, Instant now) {
        return billingQueryService.getSpends(advertisementIds, now).stream()
                .collect(Collectors.toMap(AdvertisementSpend::advertisementId, Function.identity()));
    }

    private void assertSpend(AdvertisementSpend spend, String expectedToday, String expectedThisMonth) {
        assertEquals(0, spend.today().compareTo(new BigDecimal(expectedToday)), "today: " + spend.today());
        assertEquals(
                0,
                spend.thisMonth().compareTo(new BigDecimal(expectedThisMonth)),
                "thisMonth: " + spend.thisMonth()
        );
    }

    private void insertCpm(Long advertisementId, String amount, Instant createdAt) {
        insertBilling(advertisementId, "CPM", createImpression().impressionId(), null, amount, createdAt);
    }

    private void insertCpa(Long advertisementId, String amount, Instant createdAt) {
        UUID impressionId = createImpression().impressionId();

        insertBilling(advertisementId, "CPA", impressionId, createConversion(impressionId), amount, createdAt);
    }

    private void insertBilling(
            Long advertisementId,
            String billingType,
            UUID impressionId,
            UUID conversionId,
            String amount,
            Instant createdAt
    ) {
        jdbcTemplate.update(
                """
                INSERT INTO billing (
                    billing_id,
                    advertiser_id,
                    advertisement_id,
                    impression_id,
                    conversion_id,
                    billing_type,
                    billing_amount,
                    created_at
                )
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """,
                UUID.randomUUID(),
                createAdvertiser(),
                advertisementId,
                impressionId,
                conversionId,
                billingType,
                new BigDecimal(amount),
                Timestamp.from(createdAt)
        );
    }
}
