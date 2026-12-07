package io.github.hyuk.adsettlement.billing.business;

import io.github.hyuk.adsettlement.billing.exception.DuplicateBillingRequestException;
import io.github.hyuk.adsettlement.billing.support.BillingIntegrationTestSupport;
import io.github.hyuk.adsettlement.billing.support.BillingTestApplicationConfig;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

@SpringBootTest(
        classes = BillingTestApplicationConfig.class,
        properties = {
                "spring.jpa.hibernate.ddl-auto=none",
                "spring.sql.init.mode=always",
                "spring.flyway.enabled=false",
                "billing.reservation.expiration-duration=1"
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
                            billingService.deduct(impression.impressionId());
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

                        billingService.deduct(impression.impressionId());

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
}