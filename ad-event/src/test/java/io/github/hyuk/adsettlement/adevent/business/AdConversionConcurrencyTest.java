
package io.github.hyuk.adsettlement.adevent.business;

import io.github.hyuk.adsettlement.adevent.business.model.AdSelectionAdvertisementInfo;
import io.github.hyuk.adsettlement.adevent.business.model.AdSelectionAdvertisementType;
import io.github.hyuk.adsettlement.adevent.business.port.AdSelectionQueryPort;
import io.github.hyuk.adsettlement.adevent.business.port.AdvertisementQueryPort;
import io.github.hyuk.adsettlement.adevent.exception.PurchaseConversionLimitExceededException;
import io.github.hyuk.adsettlement.adevent.presentation.dto.AdConversionRequest;
import io.github.hyuk.adsettlement.adevent.support.AdEventTestApplicationConfig;
import io.github.hyuk.adsettlement.adevent.support.PostgresTestContainerConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.when;

@SpringBootTest(
        classes = AdEventTestApplicationConfig.class,
        properties = {
                "spring.jpa.hibernate.ddl-auto=none",
                "spring.sql.init.mode=always",
                "spring.flyway.enabled=false"
        }
)
class AdConversionConcurrencyTest extends PostgresTestContainerConfig {

    @Autowired
    private AdConversionService adConversionService;

    @Autowired
    private AdSelectionQueryPort adSelectionQueryPort;

    @Autowired
    private AdvertisementQueryPort advertisementQueryPort;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void setUp() {
        jdbcTemplate.execute(
                "TRUNCATE TABLE ad_selection, advertiser RESTART IDENTITY CASCADE"
        );

        reset(adSelectionQueryPort);
        reset(advertisementQueryPort);
    }

    @Test
    void 동일한_광고_전환_정보로_동시_요청하면_하나의_전환만_저장된다()
            throws Exception {

        // given
        TestFixture fixture = createTestFixture();

        String externalConversionId = "ORDER-001";

        AdConversionRequest request = new AdConversionRequest(
                fixture.clickId(),
                externalConversionId,
                fixture.occurredAt()
        );

        int requestCount = 10;

        CountDownLatch ready = new CountDownLatch(requestCount);
        CountDownLatch start = new CountDownLatch(1);

        try (ExecutorService executor =
                     Executors.newFixedThreadPool(requestCount)) {

            List<Future<UUID>> futures = new ArrayList<>();

            try {
                // when
                for (int i = 0; i < requestCount; i++) {
                    futures.add(executor.submit(() -> {
                        ready.countDown();

                        if (!start.await(10, TimeUnit.SECONDS)) {
                            throw new IllegalStateException(
                                    "동시 요청 시작 대기 시간 초과"
                            );
                        }

                        return adConversionService.saveConversion(request);
                    }));
                }

                assertTrue(ready.await(10, TimeUnit.SECONDS));

                start.countDown();

                Set<UUID> conversionIds = new HashSet<>();

                for (Future<UUID> future : futures) {
                    conversionIds.add(future.get(30, TimeUnit.SECONDS));
                }

                // then
                assertEquals(1, conversionIds.size());

                Integer count = jdbcTemplate.queryForObject(
                        """
                        SELECT COUNT(*)
                        FROM ad_conversion
                        WHERE advertiser_id = ?
                          AND external_conversion_id = ?
                        """,
                        Integer.class,
                        fixture.advertiserId(),
                        externalConversionId
                );

                assertEquals(1, count);

            } finally {
                start.countDown();
            }
        }
    }

    @Test
    void 동일_clickId의_서로_다른_전환_10건을_동시에_요청하면_5건만_저장된다()
            throws Exception {

        // given
        TestFixture fixture = createTestFixture();

        int requestCount = 10;

        CountDownLatch ready = new CountDownLatch(requestCount);
        CountDownLatch start = new CountDownLatch(1);

        try (ExecutorService executor =
                     Executors.newFixedThreadPool(requestCount)) {

            List<Future<Boolean>> futures = new ArrayList<>();

            try {
                // when
                for (int i = 0; i < requestCount; i++) {
                    String externalConversionId = "ORDER-" + i;

                    futures.add(executor.submit(() -> {
                        ready.countDown();

                        if (!start.await(10, TimeUnit.SECONDS)) {
                            throw new IllegalStateException(
                                    "동시 요청 시작 대기 시간 초과"
                            );
                        }

                        AdConversionRequest request = new AdConversionRequest(
                                fixture.clickId(),
                                externalConversionId,
                                fixture.occurredAt()
                        );

                        try {
                            adConversionService.saveConversion(request);
                            return true;
                        } catch (PurchaseConversionLimitExceededException e) {
                            return false;
                        }
                    }));
                }

                assertTrue(ready.await(10, TimeUnit.SECONDS));

                start.countDown();

                int acceptedCount = 0;

                for (Future<Boolean> future : futures) {
                    if (future.get(30, TimeUnit.SECONDS)) {
                        acceptedCount++;
                    }
                }

                // then
                assertEquals(5, acceptedCount);

                Integer count = jdbcTemplate.queryForObject(
                        """
                        SELECT COUNT(*)
                        FROM ad_conversion
                        WHERE click_id = ?
                        """,
                        Integer.class,
                        fixture.clickId()
                );

                assertEquals(5, count);

            } finally {
                start.countDown();
            }
        }
    }

    private TestFixture createTestFixture() {
        UUID adSelectionId = UUID.randomUUID();
        UUID impressionId = UUID.randomUUID();
        UUID clickId = UUID.randomUUID();
        UUID idempotencyKey = UUID.randomUUID();

        Instant clickedAt = Instant.parse("2026-12-03T09:00:00Z");
        Instant occurredAt = clickedAt.plus(Duration.ofMinutes(5));

        Long advertisementId = 1L;

        // 광고주 생성
        Long advertiserId = jdbcTemplate.queryForObject(
                """
                INSERT INTO advertiser (
                    advertiser_name,
                    business_registration_number,
                    created_at
                )
                VALUES (?, ?, ?)
                RETURNING advertiser_id
                """,
                Long.class,
                "테스트 광고주",
                "1234567890",
                OffsetDateTime.ofInstant(
                        clickedAt.minusSeconds(60),
                        ZoneOffset.UTC
                )
        );

        // 광고 선정 데이터 생성
        jdbcTemplate.update(
                """
                INSERT INTO ad_selection (ad_selection_id)
                VALUES (?)
                """,
                adSelectionId
        );

        // 광고 노출 데이터 생성
        jdbcTemplate.update(
                """
                INSERT INTO ad_impression (
                    impression_id,
                    ad_selection_id,
                    received_at
                )
                VALUES (?, ?, ?)
                """,
                impressionId,
                adSelectionId,
                OffsetDateTime.ofInstant(
                        clickedAt.minusSeconds(30),
                        ZoneOffset.UTC
                )
        );

        // 광고 클릭 데이터 생성
        jdbcTemplate.update(
                """
                INSERT INTO ad_click (
                    click_id,
                    impression_id,
                    received_at,
                    idempotency_key
                )
                VALUES (?, ?, ?, ?)
                """,
                clickId,
                impressionId,
                OffsetDateTime.ofInstant(clickedAt, ZoneOffset.UTC),
                idempotencyKey
        );

        // AdSelectionQueryPort Mock 설정
        when(adSelectionQueryPort
                .getAdvertisementIdAndAdvertisementTypeByAdSelectionId(adSelectionId))
                .thenReturn(new AdSelectionAdvertisementInfo(
                        advertisementId,
                        AdSelectionAdvertisementType.PURCHASE
                ));

        // AdvertisementQueryPort Mock 설정
        when(advertisementQueryPort
                .getAdvertiserIdByAdvertisementId(advertisementId))
                .thenReturn(advertiserId);

        return new TestFixture(
                clickId,
                advertiserId,
                occurredAt
        );
    }

    private record TestFixture(
            UUID clickId,
            Long advertiserId,
            Instant occurredAt
    ) {
    }
}
