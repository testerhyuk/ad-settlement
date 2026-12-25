package io.github.hyuk.adsettlement.billing.business;

import io.github.hyuk.adsettlement.billing.batch.BillingTaskScheduler;
import io.github.hyuk.adsettlement.billing.persistence.enums.BillingType;
import io.github.hyuk.adsettlement.billing.persistence.enums.ReservationStatus;
import io.github.hyuk.adsettlement.billing.support.BillingIntegrationTestSupport;
import io.github.hyuk.adsettlement.billing.support.BillingTestApplicationConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 과금 실행 방식(할 일 저장 → 과금 → 실패 기록 → 재시도 → 광고 정지) 테스트
 * - BillingTaskScheduler는 @EnableScheduling 없이 등록해 자동 실행되지 않고, 테스트에서 직접 호출한다
 */
@SpringBootTest(
        classes = {BillingTestApplicationConfig.class, BillingTaskScheduler.class},
        properties = {
                "spring.jpa.hibernate.ddl-auto=none",
                "spring.sql.init.mode=always",
                "spring.flyway.enabled=false",
                "billing.reservation.expiration-duration=1",
                "billing.reservation.safety-multiplier=10",
                "billing.conversion.purchase-max-billing-count=5",
                "billing.task.fixed-delay=PT1M",
                "billing.task.retry-after=PT1M",
                "billing.task.max-attempts=5",
                "billing.task.fetch-size=100"
        }
)
class BillingTaskTest extends BillingIntegrationTestSupport {

    private static final int MAX_ATTEMPTS = 5;

    @Autowired
    private BillingExecutor billingExecutor;

    @Autowired
    private BillingTaskScheduler billingTaskScheduler;

    // ===== 실패 기록 =====

    @Test
    void 과금이_실패하면_과금_내역과_예약이_모두_취소되고_할_일에_시도_횟수와_오류가_남는다() {

        // given
        TestFixture fixture = createFixture(1);
        UUID impressionId = fixture.impressions().getFirst().impressionId();
        failBudgetDeduct(fixture);

        // when
        billingExecutor.executeCpm(impressionId);

        // then
        // 과금 트랜잭션이 롤백되어 과금 내역과 예약이 남지 않는다
        assertEquals(0L, billingRepository.count());
        assertEquals(0L, cpaReservationRepository.count());

        // 실패 기록은 새 트랜잭션으로 저장되어 남는다
        Map<String, Object> task = cpmTask(impressionId);
        assertEquals("PENDING", task.get("status"));
        assertEquals(1, task.get("attempt_count"));
        assertEquals(fixture.advertisementId(), task.get("advertisement_id"));
        assertNotNull(task.get("last_error"));
        assertNotNull(task.get("updated_at"));

        // 한 번 실패로는 광고를 멈추지 않는다
        verify(advertisementQueryPort, never()).suspend(any());
    }

    @Test
    void 최대_횟수만큼_실패하면_할_일은_FAILED_광고는_정지되고_이후_재시도하지_않는다() {

        // given
        TestFixture fixture = createFixture(1);
        UUID impressionId = fixture.impressions().getFirst().impressionId();
        failBudgetDeduct(fixture);

        // when
        for (int i = 0; i < MAX_ATTEMPTS - 1; i++) {
            billingExecutor.executeCpm(impressionId);
        }

        // then
        // 최대 횟수 전까지는 PENDING으로 남고 광고도 멈추지 않는다
        assertEquals("PENDING", cpmTask(impressionId).get("status"));
        assertEquals(MAX_ATTEMPTS - 1, cpmTask(impressionId).get("attempt_count"));
        verify(advertisementQueryPort, never()).suspend(any());

        // when
        billingExecutor.executeCpm(impressionId);

        // then
        assertEquals("FAILED", cpmTask(impressionId).get("status"));
        assertEquals(MAX_ATTEMPTS, cpmTask(impressionId).get("attempt_count"));
        verify(advertisementQueryPort, times(1)).suspend(fixture.advertisementId());

        // FAILED가 된 일은 스케줄러가 다시 집지 않는다
        clearInvocations(advertisementQueryPort);
        makeRetryable(impressionId, null, 10);

        billingTaskScheduler.runRetryScheduler();

        verify(advertisementQueryPort, never()).deduct(any(), any());
        assertEquals(MAX_ATTEMPTS, cpmTask(impressionId).get("attempt_count"));
    }

    // ===== 재시도 =====

    @Test
    void 저장된_지_retry_after가_지나지_않은_일은_재시도하지_않는다() {

        // given
        // 할 일은 방금 저장됐다 (리스너가 지금 과금 중일 수 있는 일)
        TestFixture fixture = createFixture(1);
        UUID impressionId = fixture.impressions().getFirst().impressionId();

        // when
        billingTaskScheduler.runRetryScheduler();

        // then
        assertEquals(0L, billingRepository.count());
        assertEquals("PENDING", cpmTask(impressionId).get("status"));

        // when
        // 1분이 지난 것으로 만든다
        makeRetryable(impressionId, null, 2);
        billingTaskScheduler.runRetryScheduler();

        // then
        assertEquals(1L, billingRepository.count());
        assertEquals("COMPLETED", cpmTask(impressionId).get("status"));
    }

    @Test
    void 노출_과금이_실패한_뒤_온_전환이_재시도로_노출부터_과금된_다음_과금된다() {

        // given
        TestFixture fixture = createFixture(1, "SIGN_UP");
        UUID impressionId = fixture.impressions().getFirst().impressionId();

        // 노출 과금이 실패한다
        failBudgetDeduct(fixture);
        billingExecutor.executeCpm(impressionId);

        // 전환 과금도 실패한다 (노출 과금이 만들 예약이 아직 없다)
        UUID conversionId = createConversion(impressionId);
        billingExecutor.executeCpa(impressionId, conversionId);

        assertEquals(1, cpmTask(impressionId).get("attempt_count"));
        assertEquals(1, cpaTask(conversionId).get("attempt_count"));
        assertEquals(0L, billingRepository.count());

        // 원인이 해결되고, 두 일 모두 저장된 지 1분이 지났다 (노출이 먼저 저장됨)
        when(advertisementQueryPort.deduct(eq(fixture.advertisementId()), any(BigDecimal.class)))
                .thenReturn(1);
        makeRetryable(impressionId, null, 10);
        makeRetryable(impressionId, conversionId, 5);

        // when
        billingTaskScheduler.runRetryScheduler();

        // then
        // 오래된 순서로 처리되어 노출 과금이 예약을 만든 뒤 전환이 그 예약으로 과금된다
        assertEquals("COMPLETED", cpmTask(impressionId).get("status"));
        assertEquals("COMPLETED", cpaTask(conversionId).get("status"));

        assertEquals(1L, billingRepository.countByImpressionIdAndBillingType(impressionId, BillingType.CPM));
        assertEquals(1L, billingRepository.countByImpressionIdAndBillingType(impressionId, BillingType.CPA));

        assertEquals(
                ReservationStatus.CONFIRMED,
                cpaReservationRepository.findAll().getFirst().getStatus()
        );
    }

    // ===== 동시 실행 =====

    @Test
    void 같은_일을_동시에_실행해도_한_번만_과금된다() throws Exception {

        // given
        // 커밋 후 리스너와 스케줄러가 같은 일을 동시에 집는 상황
        TestFixture fixture = createFixture(1);
        UUID impressionId = fixture.impressions().getFirst().impressionId();

        int requestCount = 10;
        CountDownLatch ready = new CountDownLatch(requestCount);
        CountDownLatch start = new CountDownLatch(1);

        try (ExecutorService executor = Executors.newFixedThreadPool(requestCount)) {
            List<Future<?>> futures = new ArrayList<>();

            try {
                // when
                for (int i = 0; i < requestCount; i++) {
                    futures.add(executor.submit(() -> {
                        ready.countDown();

                        if (!start.await(10, TimeUnit.SECONDS)) {
                            throw new IllegalStateException("동시 요청 시작 대기 시간 초과");
                        }

                        billingExecutor.executeCpm(impressionId);

                        return null;
                    }));
                }

                assertTrue(ready.await(10, TimeUnit.SECONDS));
                start.countDown();

                for (Future<?> future : futures) {
                    future.get(30, TimeUnit.SECONDS);
                }

            } finally {
                start.countDown();
            }
        }

        // then
        assertEquals(1L, billingRepository.count());
        assertEquals(1L, cpaReservationRepository.count());
        verify(advertisementQueryPort, times(1)).deduct(eq(fixture.advertisementId()), any());

        // 뒤에 온 실행은 실패가 아니라 "이미 처리됨"이라 실패 기록이 남지 않는다
        Map<String, Object> task = cpmTask(impressionId);
        assertEquals("COMPLETED", task.get("status"));
        assertEquals(0, task.get("attempt_count"));
        assertNull(task.get("last_error"));
    }

    // ===== helper =====

    private void failBudgetDeduct(TestFixture fixture) {
        when(advertisementQueryPort.deduct(eq(fixture.advertisementId()), any(BigDecimal.class)))
                .thenReturn(0);
    }

    // 저장 시각을 minutesAgo분 전으로 옮겨 재시도 대상으로 만든다
    private void makeRetryable(UUID impressionId, UUID conversionId, int minutesAgo) {
        if (conversionId == null) {
            jdbcTemplate.update(
                    """
                    UPDATE billing_task
                    SET created_at = NOW() - make_interval(mins => ?)
                    WHERE impression_id = ? AND billing_type = 'CPM'
                    """,
                    minutesAgo,
                    impressionId
            );
            return;
        }

        jdbcTemplate.update(
                """
                UPDATE billing_task
                SET created_at = NOW() - make_interval(mins => ?)
                WHERE conversion_id = ? AND billing_type = 'CPA'
                """,
                minutesAgo,
                conversionId
        );
    }

    private Map<String, Object> cpmTask(UUID impressionId) {
        return jdbcTemplate.queryForMap(
                "SELECT * FROM billing_task WHERE impression_id = ? AND billing_type = 'CPM'",
                impressionId
        );
    }

    private Map<String, Object> cpaTask(UUID conversionId) {
        return jdbcTemplate.queryForMap(
                "SELECT * FROM billing_task WHERE conversion_id = ? AND billing_type = 'CPA'",
                conversionId
        );
    }
}
