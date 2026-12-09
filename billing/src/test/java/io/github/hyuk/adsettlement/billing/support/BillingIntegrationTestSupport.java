package io.github.hyuk.adsettlement.billing.support;

import io.github.hyuk.adsettlement.billing.business.BillingService;
import io.github.hyuk.adsettlement.billing.business.model.AdSelectionInfo;
import io.github.hyuk.adsettlement.billing.business.port.AdImpressionQueryPort;
import io.github.hyuk.adsettlement.billing.business.port.AdSelectionQueryPort;
import io.github.hyuk.adsettlement.billing.business.port.AdvertisementQueryPort;
import io.github.hyuk.adsettlement.billing.persistence.BillingRepository;
import io.github.hyuk.adsettlement.billing.persistence.CpaReservationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.when;

public abstract class BillingIntegrationTestSupport
        extends PostgresTestContainerConfig {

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
     */
    protected UUID createConversion() {
        UUID conversionId = UUID.randomUUID();

        jdbcTemplate.update(
                "INSERT INTO ad_conversion (conversion_id) VALUES (?)",
                conversionId
        );

        return conversionId;
    }

    protected TestFixture createFixture(int impressionCount, String advertisementType) {

        Long advertiserId = jdbcTemplate.queryForObject(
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

        Long advertisementId = 100L;

        BigDecimal impressionPrice = new BigDecimal("1500");
        BigDecimal conversionPrice = new BigDecimal("250");

        when(advertisementQueryPort.getAdvertiserId(advertisementId))
                .thenReturn(advertiserId);

        when(advertisementQueryPort.deduct(
                eq(advertisementId),
                any(BigDecimal.class)
        )).thenReturn(1);

        List<ImpressionFixture> impressions = new ArrayList<>();

        for (int i = 0; i < impressionCount; i++) {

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

            when(adImpressionQueryPort.getAdSelectionIdByImpressionId(impressionId))
                    .thenReturn(adSelectionId);

            when(adSelectionQueryPort.getAdSelection(adSelectionId))
                    .thenReturn(new AdSelectionInfo(
                            adSelectionId,
                            advertisementId,
                            advertisementType,
                            impressionPrice,
                            conversionPrice
                    ));

            impressions.add(
                    new ImpressionFixture(impressionId, adSelectionId)
            );
        }

        return new TestFixture(
                advertiserId,
                advertisementId,
                impressions
        );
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