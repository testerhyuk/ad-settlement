package io.github.hyuk.adsettlement.billing.support;

import io.github.hyuk.adsettlement.billing.business.BillingService;
import io.github.hyuk.adsettlement.billing.business.model.AdSelectionInfo;
import io.github.hyuk.adsettlement.billing.business.port.AdImpressionQueryPort;
import io.github.hyuk.adsettlement.billing.business.port.AdSelectionQueryPort;
import io.github.hyuk.adsettlement.billing.business.port.AdvertisementQueryPort;
import io.github.hyuk.adsettlement.billing.persistence.BillingRepository;
import io.github.hyuk.adsettlement.billing.persistence.CpaReservationRepository;
import io.github.hyuk.adsettlement.billing.persistence.enums.ReservationStatus;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.when;

public abstract class BillingIntegrationTestSupport
        extends PostgresTestContainerConfig {

    // 픽스처의 전환 단가 (전환 때 청구할 돈)
    protected static final BigDecimal CONVERSION_PRICE = new BigDecimal("10000");

    // 픽스처의 1,000회 노출당 예상 전환 수
    protected static final BigDecimal EXPECTED_CONVERSIONS = new BigDecimal("0.04");

    // 노출 때 미리 빼는 돈 = 전환 단가 × 예상 전환 수 × 안전 배수 / 1000
    protected static final BigDecimal RESERVATION_AMOUNT = new BigDecimal("4");

    @Autowired
    protected BillingService billingService;

    @Autowired
    protected BillingRepository billingRepository;

    @Autowired
    protected CpaReservationRepository cpaReservationRepository;

    @Autowired
    protected JdbcTemplate jdbcTemplate;

    @Autowired
    protected AdImpressionQueryPort adImpressionQueryPort;

    @Autowired
    protected AdSelectionQueryPort adSelectionQueryPort;

    @Autowired
    protected AdvertisementQueryPort advertisementQueryPort;

    @BeforeEach
    protected void cleanDatabaseAndResetMocks() {
        jdbcTemplate.execute("""
                TRUNCATE TABLE
                    billing_task,
                    cpa_reservation,
                    billing,
                    ad_conversion,
                    ad_impression,
                    ad_selection,
                    advertiser
                RESTART IDENTITY CASCADE
                """);

        reset(
                adImpressionQueryPort,
                adSelectionQueryPort,
                advertisementQueryPort
        );
    }

    protected TestFixture createFixture(int impressionCount) {
        return createFixture(impressionCount, "SIGN_UP");
    }

    /**
     * 전환 과금 테스트용 전환 데이터 생성
     * - billing.conversion_id가 ad_conversion을 참조하므로 실제 행을 만들어 둔다
     * - 실제 흐름처럼 전환을 저장할 때 CPA 할 일(PENDING)도 함께 만든다
     *   할 일이 없으면 deductCpa가 완료 표시(completeCpa)에서 0행을 받아 과금하지 않고 끝난다
     */
    protected UUID createConversion(UUID impressionId) {
        UUID conversionId = UUID.randomUUID();

        jdbcTemplate.update(
                "INSERT INTO ad_conversion (conversion_id) VALUES (?)",
                conversionId
        );

        insertBillingTask("CPA", impressionId, conversionId);

        return conversionId;
    }

    /**
     * 과금 할 일을 PENDING, 시도 횟수 0으로 저장한다 (BillingTaskAppender와 같은 값)
     */
    protected void insertBillingTask(String billingType, UUID impressionId, UUID conversionId) {
        jdbcTemplate.update(
                """
                INSERT INTO billing_task (
                    task_id,
                    billing_type,
                    impression_id,
                    conversion_id,
                    status,
                    attempt_count,
                    created_at
                )
                VALUES (?, ?, ?, ?, 'PENDING', 0, NOW())
                """,
                UUID.randomUUID(),
                billingType,
                impressionId,
                conversionId
        );
    }

    /**
     * 환불 배치 테스트용 CPA 예약 생성
     * - BillingService를 거치지 않고 원하는 상태/만료 시각의 예약을 바로 만든다
     * - cpa_reservation이 advertiser, ad_impression을 참조하므로 필요한 행을 함께 만든다
     * - 전환 단가는 CONVERSION_PRICE로 저장한다
     *
     * @return 생성한 예약의 reservationId
     */
    protected UUID createReservation(
            Long advertisementId,
            BigDecimal reservationAmount,
            ReservationStatus status,
            Instant expiresAt
    ) {
        Long advertiserId = createAdvertiser();
        UUID impressionId = createImpression().impressionId();
        UUID reservationId = UUID.randomUUID();

        jdbcTemplate.update(
                """
                INSERT INTO cpa_reservation (
                    reservation_id,
                    advertiser_id,
                    advertisement_id,
                    advertisement_type,
                    impression_id,
                    reservation_amount,
                    conversion_price,
                    status,
                    created_at,
                    expires_at
                )
                VALUES (?, ?, ?, 'SIGN_UP', ?, ?, ?, ?, ?, ?)
                """,
                reservationId,
                advertiserId,
                advertisementId,
                impressionId,
                reservationAmount,
                CONVERSION_PRICE,
                status.name(),
                Timestamp.from(expiresAt.minus(Duration.ofHours(1))),
                Timestamp.from(expiresAt)
        );

        return reservationId;
    }

    protected TestFixture createFixture(int impressionCount, String advertisementType) {

        Long advertiserId = createAdvertiser();

        Long advertisementId = 100L;

        BigDecimal impressionPrice = new BigDecimal("1500");

        when(advertisementQueryPort.getAdvertiserId(advertisementId))
                .thenReturn(advertiserId);

        when(advertisementQueryPort.deduct(
                eq(advertisementId),
                any(BigDecimal.class)
        )).thenReturn(1);

        List<ImpressionFixture> impressions = new ArrayList<>();

        for (int i = 0; i < impressionCount; i++) {

            ImpressionFixture impression = createImpression();
            UUID adSelectionId = impression.adSelectionId();
            UUID impressionId = impression.impressionId();

            when(adImpressionQueryPort.getAdSelectionIdByImpressionId(impressionId))
                    .thenReturn(adSelectionId);

            when(adSelectionQueryPort.getAdSelection(adSelectionId))
                    .thenReturn(new AdSelectionInfo(
                            adSelectionId,
                            advertisementId,
                            advertisementType,
                            impressionPrice,
                            CONVERSION_PRICE,
                            EXPECTED_CONVERSIONS
                    ));

            impressions.add(impression);
        }

        return new TestFixture(
                advertiserId,
                advertisementId,
                impressions
        );
    }

    protected Long createAdvertiser() {
        return jdbcTemplate.queryForObject(
                """
                INSERT INTO advertiser (
                    advertiser_name,
                    business_registration_number,
                    created_at
                )
                VALUES (?, ?, NOW())
                RETURNING advertiser_id
                """,
                Long.class,
                "테스트 광고주",
                UUID.randomUUID().toString()
                        .replace("-", "")
                        .substring(0, 10)
        );
    }

    protected ImpressionFixture createImpression() {
        UUID adSelectionId = UUID.randomUUID();
        UUID impressionId = UUID.randomUUID();

        jdbcTemplate.update(
                "INSERT INTO ad_selection (ad_selection_id) VALUES (?)",
                adSelectionId
        );

        jdbcTemplate.update(
                """
                INSERT INTO ad_impression (
                    impression_id,
                    ad_selection_id,
                    received_at
                )
                VALUES (?, ?, NOW())
                """,
                impressionId,
                adSelectionId
        );

        // 실제 흐름처럼 노출을 저장할 때 CPM 할 일(PENDING)도 함께 만든다
        insertBillingTask("CPM", impressionId, null);

        return new ImpressionFixture(impressionId, adSelectionId);
    }

    protected record TestFixture(
            Long advertiserId,
            Long advertisementId,
            List<ImpressionFixture> impressions
    ) {
    }

    protected record ImpressionFixture(
            UUID impressionId,
            UUID adSelectionId
    ) {
    }
}