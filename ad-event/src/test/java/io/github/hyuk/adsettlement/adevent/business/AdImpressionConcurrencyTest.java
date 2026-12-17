
package io.github.hyuk.adsettlement.adevent.business;

import io.github.hyuk.adsettlement.adevent.business.event.ImpressionCollectedEvent;
import io.github.hyuk.adsettlement.adevent.business.port.AdSelectionQueryPort;
import io.github.hyuk.adsettlement.adevent.support.AdEventTestApplicationConfig;
import io.github.hyuk.adsettlement.adevent.support.ImpressionEventRecorder;
import io.github.hyuk.adsettlement.adevent.support.PostgresTestContainerConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.Optional;
import java.time.Instant;
import java.time.Duration;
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
class AdImpressionConcurrencyTest extends PostgresTestContainerConfig {

    @Autowired
    private ImpressionEventRecorder impressionEventRecorder;

    @Autowired
    private AdImpressionService adImpressionService;

    @Autowired
    private AdSelectionQueryPort adSelectionQueryPort;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void setUp() {
        jdbcTemplate.execute(
            "TRUNCATE TABLE ad_selection CASCADE"
        );

        reset(adSelectionQueryPort);
        impressionEventRecorder.clear();
    }

    @Test
    void 동일한_광고_선정_정보로_동시_요청하면_하나의_노출만_저장된다()
            throws Exception {

        // given
        UUID adSelectionId = UUID.randomUUID();

        jdbcTemplate.update(
                "INSERT INTO ad_selection (ad_selection_id) VALUES (?)",
                adSelectionId
        );

        when(adSelectionQueryPort.findExpiresAt(adSelectionId))
                .thenReturn(Optional.of(Instant.now().plus(Duration.ofHours(1))));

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

                        return adImpressionService.saveImpression(adSelectionId);
                    }));
                }

                // 모든 스레드가 준비될 때까지 대기
                assertTrue(ready.await(10, TimeUnit.SECONDS));

                // 모든 스레드에 동시 시작 신호 전달
                start.countDown();

                // 결과 수집
                Set<UUID> impressionIds = new HashSet<>();

                for (Future<UUID> future : futures) {
                    impressionIds.add(future.get(30, TimeUnit.SECONDS));
                }

                // then
                // 모든 요청이 동일한 impressionId를 반환했는지 검증
                assertEquals(1, impressionIds.size());

                // 실제 DB에 저장된 노출 데이터가 1건인지 검증
                Integer count = jdbcTemplate.queryForObject(
                        """
                        SELECT COUNT(*)
                        FROM ad_impression
                        WHERE ad_selection_id = ?
                        """,
                        Integer.class,
                        adSelectionId
                );

                assertEquals(1, count);

                // 노출 이벤트도 1번만 발행됐는지 검증 (과금이 1번만 실행됨)
                List<ImpressionCollectedEvent> events = impressionEventRecorder.getEvents();

                assertEquals(1, events.size());
                assertEquals(impressionIds.iterator().next(), events.get(0).impressionId());

            } finally {
                // 예외 발생 시에도 대기 중인 스레드에 시작 신호 전달
                start.countDown();
            }
        }
    }
}
