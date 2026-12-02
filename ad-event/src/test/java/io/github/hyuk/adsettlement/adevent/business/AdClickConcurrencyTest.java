
package io.github.hyuk.adsettlement.adevent.business;

import io.github.hyuk.adsettlement.adevent.business.port.AdSelectionQueryPort;
import io.github.hyuk.adsettlement.adevent.presentation.dto.AdClickResponse;
import io.github.hyuk.adsettlement.adevent.support.AdEventTestApplicationConfig;
import io.github.hyuk.adsettlement.adevent.support.PostgresTestContainerConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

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
class AdClickConcurrencyTest extends PostgresTestContainerConfig {

    @Autowired
    private AdClickService adClickService;

    @Autowired
    private AdSelectionQueryPort adSelectionQueryPort;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void setUp() {
        jdbcTemplate.update("DELETE FROM ad_click");
        jdbcTemplate.update("DELETE FROM ad_impression");
        jdbcTemplate.update("DELETE FROM ad_selection");

        reset(adSelectionQueryPort);
    }

    @Test
    void 동일한_멱등성_키로_동시_요청하면_하나의_클릭만_저장된다()
            throws Exception {

        // given
        UUID adSelectionId = UUID.randomUUID();
        UUID impressionId = UUID.randomUUID();
        UUID idempotencyKey = UUID.randomUUID();

        String landingUrl = "https://advertiser.com/product";

        // 실제 광고 선정 데이터 생성
        jdbcTemplate.update(
                "INSERT INTO ad_selection (ad_selection_id) VALUES (?)",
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
                VALUES (?, ?, NOW())
                """,
                impressionId,
                adSelectionId
        );

        // 랜딩 URL 조회는 Bidding 모듈 대신 Mock 처리
        when(adSelectionQueryPort.getLandingUrl(adSelectionId))
                .thenReturn(landingUrl);

        int requestCount = 10;

        CountDownLatch ready = new CountDownLatch(requestCount);
        CountDownLatch start = new CountDownLatch(1);

        try (ExecutorService executor =
                     Executors.newFixedThreadPool(requestCount)) {

            List<Future<AdClickResponse>> futures = new ArrayList<>();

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

                        return adClickService.saveClick(
                                impressionId,
                                idempotencyKey
                        );
                    }));
                }

                // 모든 스레드가 준비될 때까지 대기
                assertTrue(ready.await(10, TimeUnit.SECONDS));

                // 모든 스레드에 동시 시작 신호 전달
                start.countDown();

                // 결과 수집
                Set<UUID> clickIds = new HashSet<>();

                for (Future<AdClickResponse> future : futures) {
                    AdClickResponse response =
                            future.get(30, TimeUnit.SECONDS);

                    clickIds.add(response.clickId());

                    assertEquals(landingUrl, response.landingUrl());
                }

                // 모든 요청이 동일한 clickId를 반환하는지 검증
                assertEquals(1, clickIds.size());

                // 실제 DB에 저장된 클릭 데이터가 1건인지 검증
                Integer count = jdbcTemplate.queryForObject(
                        """
                        SELECT COUNT(*)
                        FROM ad_click
                        WHERE idempotency_key = ?
                        """,
                        Integer.class,
                        idempotencyKey
                );

                assertEquals(1, count);

            } finally {
                // 대기 중인 스레드에 시작 신호 전달
                start.countDown();
            }
        }
    }
}
