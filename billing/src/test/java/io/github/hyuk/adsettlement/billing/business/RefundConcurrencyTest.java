package io.github.hyuk.adsettlement.billing.business;

import io.github.hyuk.adsettlement.billing.persistence.enums.BillingType;
import io.github.hyuk.adsettlement.billing.persistence.enums.ReservationStatus;
import io.github.hyuk.adsettlement.billing.business.model.ExpiredReservationInfo;
import io.github.hyuk.adsettlement.billing.support.BillingIntegrationTestSupport;
import io.github.hyuk.adsettlement.billing.support.BillingTestApplicationConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

@SpringBootTest(
        classes = {BillingTestApplicationConfig.class, CpaReservationRefundService.class},
        properties = {
                "spring.jpa.hibernate.ddl-auto=none",
                "spring.sql.init.mode=always",
                "spring.flyway.enabled=false",
                "billing.reservation.expiration-duration=1",
                "billing.reservation.safety-multiplier=10",
                "billing.conversion.purchase-max-billing-count=5"
        }
)
class RefundConcurrencyTest extends BillingIntegrationTestSupport {

    private static final Long AD_A = 100L;
    private static final Long AD_B = 200L;
    // 노출 때 미리 뺀 돈
    private static final BigDecimal AMOUNT = new BigDecimal("250");
    private static final Instant EXPIRED_AT = Instant.parse("2026-01-01T00:00:00Z");

    @Autowired
    private CpaReservationRefundService refundService;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @BeforeEach
    void stubBudgetDeduct() {
        // 환불된 예약에 전환이 오면 예산을 재차감한다
        when(advertisementQueryPort.deduct(any(), any())).thenReturn(1);
        // stubbing 호출이 검증에 잡히지 않게 한다
        clearInvocations(advertisementQueryPort);
    }

    // ===== 환불 vs 전환: 순서를 고정한 테스트 =====

    @Test
    void 전환이_먼저_잠그면_환불은_기다렸다가_건너뛴다() throws Exception {

        // given
        ExpiredReservationInfo reservation = createExpired(AD_A);
        UUID impressionId = findImpressionId(reservation);
        UUID conversionId = createConversion(impressionId);

        // when
        int refundedCount = runWhileFirstHoldsLock(
                () -> {
                    billingService.deductCpa(impressionId, conversionId);
                    return null;
                },
                () -> refundService.refund(List.of(reservation))
        );

        // then
        // 환불 없이, 선차감한 금액을 뺀 나머지만 차감한다
        assertEquals(0, refundedCount);
        assertConfirmedAndBilledOnce(reservation, impressionId);
        verifyOnlyRemainingDeducted();
    }

    @Test
    void 환불이_먼저_처리되면_전환은_기다렸다가_예산을_재차감한다() throws Exception {

        // given
        ExpiredReservationInfo reservation = createExpired(AD_A);
        UUID impressionId = findImpressionId(reservation);
        UUID conversionId = createConversion(impressionId);

        // when
        runWhileFirstHoldsLock(
                () -> refundService.refund(List.of(reservation)),
                () -> {
                    billingService.deductCpa(impressionId, conversionId);
                    return null;
                }
        );

        // then
        // 선차감한 금액을 돌려줬으므로 전환 단가 전액을 차감한다
        assertConfirmedAndBilledOnce(reservation, impressionId);
        verifyRestoredAndDeducted();
    }

    // ===== 환불 vs 전환: 동시에 시작하는 테스트 =====

    @RepeatedTest(20)
    void 환불과_전환이_동시에_와도_전환은_한_번만_과금되고_예산이_맞다() throws Exception {

        // given
        ExpiredReservationInfo reservation = createExpired(AD_A);
        UUID impressionId = findImpressionId(reservation);
        UUID conversionId = createConversion(impressionId);

        // when
        List<Integer> results = runConcurrently(List.of(
                () -> refundService.refund(List.of(reservation)),
                () -> {
                    billingService.deductCpa(impressionId, conversionId);
                    return 0;
                }
        ));

        // then
        // 누가 먼저든 최종 상태와 과금 건수는 같다
        assertConfirmedAndBilledOnce(reservation, impressionId);

        int refundedCount = results.getFirst();

        if (refundedCount == 1) {
            // 환불이 먼저: 선차감 금액 복구 1번 + 전환 단가 전액 차감 1번
            verifyRestoredAndDeducted();
        } else {
            // 전환이 먼저: 나머지 차감 1번
            verifyOnlyRemainingDeducted();
        }
    }

    // ===== 환불 중복 실행 =====

    @RepeatedTest(5)
    void 같은_예약을_동시에_환불해도_예산은_한_번만_복구된다() throws Exception {

        // given
        // 광고 A 5건, 광고 B 5건
        List<ExpiredReservationInfo> reservations = new ArrayList<>();

        for (int i = 0; i < 5; i++) {
            reservations.add(createExpired(AD_A));
            reservations.add(createExpired(AD_B));
        }

        // when
        // 서버 3대가 같은 예약을 읽어 동시에 환불하는 상황
        Callable<Integer> refund = () -> refundService.refund(reservations);
        List<Integer> refundedCounts = runConcurrently(List.of(refund, refund, refund));

        // then
        assertEquals(10, refundedCounts.stream().mapToInt(Integer::intValue).sum());

        for (ExpiredReservationInfo reservation : reservations) {
            assertEquals("REFUNDED", findStatus(reservation));
        }

        // 모든 스레드가 같은 순서로 잠그므로, 첫 예약을 잡은 스레드가 전부 환불하고 나머지는 0건이 된다
        BigDecimal expectedAmount = AMOUNT.multiply(BigDecimal.valueOf(5));
        verify(advertisementQueryPort, times(1)).restore(AD_A, expectedAmount);
        verify(advertisementQueryPort, times(1)).restore(AD_B, expectedAmount);
        verifyNoMoreInteractions(advertisementQueryPort);
    }

    // ===== 검증 =====

    private void assertConfirmedAndBilledOnce(ExpiredReservationInfo reservation, UUID impressionId) {
        assertEquals("CONFIRMED", findStatus(reservation));
        assertEquals(
                1L,
                billingRepository.countByImpressionIdAndBillingType(impressionId, BillingType.CPA)
        );
    }

    private void verifyRestoredAndDeducted() {
        verify(advertisementQueryPort, times(1)).restore(
                eq(AD_A),
                argThat(amount -> amount.compareTo(AMOUNT) == 0)
        );
        verify(advertisementQueryPort, times(1)).deduct(
                eq(AD_A),
                argThat(amount -> amount.compareTo(CONVERSION_PRICE) == 0)
        );
        verifyNoMoreInteractions(advertisementQueryPort);
    }

    private void verifyOnlyRemainingDeducted() {
        verify(advertisementQueryPort, times(1)).deduct(
                eq(AD_A),
                argThat(amount -> amount.compareTo(CONVERSION_PRICE.subtract(AMOUNT)) == 0)
        );
        verifyNoMoreInteractions(advertisementQueryPort);
    }

    // ===== 동시 실행 헬퍼 =====

    /**
     * first가 예약 행을 잠근 채 커밋하지 않은 동안 second를 실행한다
     * 1. first 실행 (트랜잭션을 열어 둬서 잠금 유지)
     * 2. second 실행 → DB에서 실제로 잠금을 기다리는지 확인
     * 3. first 커밋 → second가 이어서 실행됨
     *
     * @return second의 결과
     */
    private <T> T runWhileFirstHoldsLock(Callable<?> first, Callable<T> second) throws Exception {
        CountDownLatch firstExecuted = new CountDownLatch(1);
        CountDownLatch commitFirst = new CountDownLatch(1);

        try (ExecutorService executor = Executors.newFixedThreadPool(2)) {
            try {
                Future<?> firstFuture = executor.submit(() ->
                        new TransactionTemplate(transactionManager).execute(status -> {
                            try {
                                first.call();
                                firstExecuted.countDown();

                                if (!commitFirst.await(30, TimeUnit.SECONDS)) {
                                    throw new IllegalStateException("커밋 대기 시간 초과");
                                }

                                return null;
                            } catch (Exception exception) {
                                throw new IllegalStateException(exception);
                            }
                        })
                );

                assertTrue(firstExecuted.await(10, TimeUnit.SECONDS));

                Future<T> secondFuture = executor.submit(second);
                waitUntilBlockedByLock();

                commitFirst.countDown();

                firstFuture.get(30, TimeUnit.SECONDS);
                return secondFuture.get(30, TimeUnit.SECONDS);

            } finally {
                commitFirst.countDown();
            }
        }
    }

    // 잠금을 기다리는 DB 세션이 생길 때까지 기다린다
    private void waitUntilBlockedByLock() throws InterruptedException {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);

        while (System.nanoTime() < deadline) {
            Long waitingCount = jdbcTemplate.queryForObject(
                    """
                    SELECT COUNT(*)
                    FROM pg_stat_activity
                    WHERE datname = current_database()
                      AND wait_event_type = 'Lock'
                    """,
                    Long.class
            );

            if (waitingCount != null && waitingCount > 0) return;

            Thread.sleep(20);
        }

        fail("두 번째 작업이 잠금을 기다리지 않았습니다");
    }

    /**
     * 작업들을 동시에 시작하고, 결과를 작업 순서대로 반환한다
     */
    private <T> List<T> runConcurrently(List<Callable<T>> tasks) throws Exception {
        CountDownLatch ready = new CountDownLatch(tasks.size());
        CountDownLatch start = new CountDownLatch(1);

        try (ExecutorService executor = Executors.newFixedThreadPool(tasks.size())) {
            try {
                List<Future<T>> futures = new ArrayList<>();

                for (Callable<T> task : tasks) {
                    futures.add(executor.submit(() -> {
                        ready.countDown();

                        if (!start.await(10, TimeUnit.SECONDS)) {
                            throw new IllegalStateException("동시 요청 시작 대기 시간 초과");
                        }

                        return task.call();
                    }));
                }

                // 모든 스레드 준비 대기
                assertTrue(ready.await(10, TimeUnit.SECONDS));

                // 동시 시작
                start.countDown();

                List<T> results = new ArrayList<>();

                for (Future<T> future : futures) {
                    results.add(future.get(30, TimeUnit.SECONDS));
                }

                return results;

            } finally {
                start.countDown();
            }
        }
    }

    // ===== 데이터 헬퍼 =====

    private ExpiredReservationInfo createExpired(Long advertisementId) {
        UUID reservationId = createReservation(
                advertisementId,
                AMOUNT,
                ReservationStatus.RESERVED,
                EXPIRED_AT
        );

        return new ExpiredReservationInfo(reservationId, advertisementId, AMOUNT);
    }

    private UUID findImpressionId(ExpiredReservationInfo reservation) {
        return jdbcTemplate.queryForObject(
                "SELECT impression_id FROM cpa_reservation WHERE reservation_id = ?",
                UUID.class,
                reservation.reservationId()
        );
    }

    private String findStatus(ExpiredReservationInfo reservation) {
        return jdbcTemplate.queryForObject(
                "SELECT status FROM cpa_reservation WHERE reservation_id = ?",
                String.class,
                reservation.reservationId()
        );
    }
}
