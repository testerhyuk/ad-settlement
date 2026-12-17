package io.github.hyuk.adsettlement.billing.business;

import io.github.hyuk.adsettlement.billing.exception.DuplicateBillingRequestException;
import io.github.hyuk.adsettlement.billing.persistence.enums.BillingType;
import io.github.hyuk.adsettlement.billing.persistence.enums.ReservationStatus;
import io.github.hyuk.adsettlement.billing.support.BillingIntegrationTestSupport;
import io.github.hyuk.adsettlement.billing.support.BillingTestApplicationConfig;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

@SpringBootTest(
        classes = BillingTestApplicationConfig.class,
        properties = {
                "spring.jpa.hibernate.ddl-auto=none",
                "spring.sql.init.mode=always",
                "spring.flyway.enabled=false",
                "billing.reservation.expiration-duration=1",
                "billing.conversion.purchase-max-billing-count=5"
        }
)
class BillingConcurrencyTest extends BillingIntegrationTestSupport {

    @Test
    void 동일한_impressionId로_동시_요청하면_한_건만_과금된다() throws Exception {
        // given
        TestFixture fixture = createFixture(1);
        var impression = fixture.impressions().getFirst();

        int requestCount = 10;

        CountDownLatch ready = new CountDownLatch(requestCount);
        CountDownLatch start = new CountDownLatch(1);

        try (ExecutorService executor =
                     Executors.newFixedThreadPool(requestCount)) {

            List<Future<Boolean>> futures = new ArrayList<>();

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

                        try {
                            billingService.deductCpm(impression.impressionId());
                            return true;

                        } catch (DuplicateBillingRequestException exception) {
                            return false;
                        }
                    }));
                }

                // 모든 스레드 준비 대기
                assertTrue(ready.await(10, TimeUnit.SECONDS));

                // 동시 시작
                start.countDown();

                int successCount = 0;
                int duplicateCount = 0;

                for (Future<Boolean> future : futures) {
                    if (future.get(30, TimeUnit.SECONDS)) {
                        successCount++;
                    } else {
                        duplicateCount++;
                    }
                }

                // then
                assertEquals(1, successCount);
                assertEquals(requestCount - 1, duplicateCount);

                assertEquals(1L, billingRepository.count());
                assertEquals(1L, cpaReservationRepository.count());

                // 예산 차감 요청도 한 번만 수행
                verify(advertisementQueryPort, times(1)).deduct(
                        eq(fixture.advertisementId()),
                        any()
                );

            } finally {
                start.countDown();
            }
        }
    }

    @Test
    void 서로_다른_impressionId로_동시_요청하면_각각_과금된다() throws Exception {
        // given
        int requestCount = 10;

        TestFixture fixture = createFixture(requestCount);

        CountDownLatch ready = new CountDownLatch(requestCount);
        CountDownLatch start = new CountDownLatch(1);

        try (ExecutorService executor =
                     Executors.newFixedThreadPool(requestCount)) {

            List<Future<?>> futures = new ArrayList<>();

            try {
                // when
                for (var impression : fixture.impressions()) {

                    futures.add(executor.submit(() -> {
                        ready.countDown();

                        if (!start.await(10, TimeUnit.SECONDS)) {
                            throw new IllegalStateException(
                                    "동시 요청 시작 대기 시간 초과"
                            );
                        }

                        billingService.deductCpm(impression.impressionId());

                        return null;
                    }));
                }

                // 모든 스레드 준비 대기
                assertTrue(ready.await(10, TimeUnit.SECONDS));

                // 동시 시작
                start.countDown();

                for (Future<?> future : futures) {
                    future.get(30, TimeUnit.SECONDS);
                }

                // then
                assertEquals(requestCount, billingRepository.count());
                assertEquals(requestCount, cpaReservationRepository.count());

                verify(advertisementQueryPort, times(requestCount)).deduct(
                        eq(fixture.advertisementId()),
                        any()
                );

            } finally {
                start.countDown();
            }
        }
    }

    @Test
    void RESERVED_상태에서_동일_노출의_SIGN_UP_전환이_동시에_오면_한_건만_과금된다() throws Exception {
        // given
        TestFixture fixture = createFixture(1, "SIGN_UP");
        UUID impressionId = fixture.impressions().getFirst().impressionId();

        billingService.deductCpm(impressionId);
        clearInvocations(advertisementQueryPort);

        int requestCount = 10;

        // when
        runConcurrentConversions(impressionId, requestCount);

        // then
        // 첫 전환만 선차감분으로 과금되고, 나머지는 CONFIRMED를 보고 과금하지 않는다
        assertEquals(1L, countCpaBillings(impressionId));
        verify(advertisementQueryPort, never()).deduct(any(), any());
        assertEquals(ReservationStatus.CONFIRMED, reservationStatus(impressionId));
    }

    @Test
    void 동일_노출의_PURCHASE_전환이_동시에_오면_최대_과금_횟수까지만_과금된다() throws Exception {
        // given
        TestFixture fixture = createFixture(1, "PURCHASE");
        UUID impressionId = fixture.impressions().getFirst().impressionId();

        billingService.deductCpm(impressionId);
        clearInvocations(advertisementQueryPort);

        int purchaseMaxBillingCount = 5;
        int requestCount = 10;

        // when
        runConcurrentConversions(impressionId, requestCount);

        // then
        // 동시에 들어와도 최대 과금 횟수를 넘지 않는다
        assertEquals(purchaseMaxBillingCount, countCpaBillings(impressionId));

        // 첫 전환은 선차감분을 사용하므로 예산 차감은 (최대 횟수 - 1)번
        verify(advertisementQueryPort, times(purchaseMaxBillingCount - 1)).deduct(
                eq(fixture.advertisementId()),
                argThat(amount -> amount.compareTo(new BigDecimal("250")) == 0)
        );

        assertEquals(ReservationStatus.CONFIRMED, reservationStatus(impressionId));
    }

    /**
     * 같은 노출에 대해 서로 다른 전환 requestCount건을 동시에 과금 요청한다
     */
    private void runConcurrentConversions(UUID impressionId, int requestCount) throws Exception {
        List<UUID> conversionIds = new ArrayList<>();

        for (int i = 0; i < requestCount; i++) {
            conversionIds.add(createConversion());
        }

        CountDownLatch ready = new CountDownLatch(requestCount);
        CountDownLatch start = new CountDownLatch(1);

        try (ExecutorService executor =
                     Executors.newFixedThreadPool(requestCount)) {

            List<Future<?>> futures = new ArrayList<>();

            try {
                for (UUID conversionId : conversionIds) {
                    futures.add(executor.submit(() -> {
                        ready.countDown();

                        if (!start.await(10, TimeUnit.SECONDS)) {
                            throw new IllegalStateException(
                                    "동시 요청 시작 대기 시간 초과"
                            );
                        }

                        billingService.deductCpa(impressionId, conversionId);

                        return null;
                    }));
                }

                // 모든 스레드 준비 대기
                assertTrue(ready.await(10, TimeUnit.SECONDS));

                // 동시 시작
                start.countDown();

                for (Future<?> future : futures) {
                    future.get(30, TimeUnit.SECONDS);
                }

            } finally {
                start.countDown();
            }
        }
    }

    private long countCpaBillings(UUID impressionId) {
        return billingRepository.countByImpressionIdAndBillingType(impressionId, BillingType.CPA);
    }

    private ReservationStatus reservationStatus(UUID impressionId) {
        return cpaReservationRepository.findAll().stream()
                .filter(reservation -> impressionId.equals(reservation.getImpressionId()))
                .findFirst()
                .orElseThrow()
                .getStatus();
    }
}