
package io.github.hyuk.adsettlement.adevent.business;

import io.github.hyuk.adsettlement.adevent.business.event.ConversionCollectedEvent;
import io.github.hyuk.adsettlement.adevent.business.port.AdSelectionQueryPort;
import io.github.hyuk.adsettlement.adevent.business.port.AdvertisementQueryPort;
import io.github.hyuk.adsettlement.adevent.presentation.dto.AdConversionRequest;
import io.github.hyuk.adsettlement.adevent.support.AdEventTestApplicationConfig;
import io.github.hyuk.adsettlement.adevent.support.ConversionEventRecorder;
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

    @Autowired
    private ConversionEventRecorder conversionEventRecorder;

    @BeforeEach
    void setUp() {
        // 광고 선정부터 전환까지 연결된 데이터 초기화
        jdbcTemplate.execute(
                "TRUNCATE TABLE ad_selection, advertiser RESTART IDENTITY CASCADE"
        );

        reset(adSelectionQueryPort);
        reset(advertisementQueryPort);
        conversionEventRecorder.clear();
    }

    @Test
    void 동일한_광고_전환_정보로_동시_요청하면_하나의_전환만_저장된다() throws Exception {
        // given
        UUID adSelectionId = UUID.randomUUID();
        UUID impressionId = UUID.randomUUID();
        UUID clickId = UUID.randomUUID();
        UUID idempotencyKey = UUID.randomUUID();

        String externalConversionId = "ORDER-001";

        Instant clickedAt = Instant.parse("2026-12-03T09:00:00Z");
        Instant occurredAt = clickedAt.plus(Duration.ofMinutes(5));

        Long advertisementId = 1L;

        // 실제 광고주 데이터 생성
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

        // 실제 광고 선정 데이터 생성
        jdbcTemplate.update(
                """
                INSERT INTO ad_selection (
                    ad_selection_id
                )
                VALUES (?)
                """,
                adSelectionId
        );

        // 실제 광고 노출 데이터 생성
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

        // 실제 광고 클릭 데이터 생성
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

        AdConversionRequest request = new AdConversionRequest(
                clickId,
                externalConversionId,
                occurredAt
        );

        when(adSelectionQueryPort.getAdvertisementIdByAdSelectionId(adSelectionId))
                .thenReturn(advertisementId);

        when(advertisementQueryPort.getAdvertiserIdByAdvertisementId(advertisementId))
                .thenReturn(advertiserId);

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

                // 모든 스레드가 준비될 때까지 대기
                assertTrue(ready.await(10, TimeUnit.SECONDS));

                // 모든 스레드에 동시 시작 신호 전달
                start.countDown();

                // 결과 수집
                Set<UUID> conversionIds = new HashSet<>();

                for (Future<UUID> future : futures) {
                    conversionIds.add(future.get(30, TimeUnit.SECONDS));
                }

                // 모든 요청이 동일한 conversionId를 반환했는지 검증
                assertEquals(1, conversionIds.size());

                // 실제 DB에 저장된 전환 데이터가 1건인지 검증
                Integer count = jdbcTemplate.queryForObject(
                        """
                        SELECT COUNT(*)
                        FROM ad_conversion
                        WHERE advertiser_id = ?
                          AND external_conversion_id = ?
                        """,
                        Integer.class,
                        advertiserId,
                        externalConversionId
                );

                assertEquals(1, count);

                // 전환 이벤트도 1번만 발행됐는지 검증 (전환 과금이 1번만 실행됨)
                List<ConversionCollectedEvent> events = conversionEventRecorder.getEvents();

                assertEquals(1, events.size());
                assertEquals(impressionId, events.get(0).impressionId());
                assertEquals(conversionIds.iterator().next(), events.get(0).conversionId());

            } finally {
                // 대기 중인 스레드에 시작 신호 전달
                start.countDown();
            }
        }
    }
}
