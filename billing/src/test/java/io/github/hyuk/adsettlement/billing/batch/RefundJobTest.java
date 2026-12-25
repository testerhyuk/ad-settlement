package io.github.hyuk.adsettlement.billing.batch;

import io.github.hyuk.adsettlement.billing.persistence.enums.BillingType;
import io.github.hyuk.adsettlement.billing.persistence.enums.ReservationStatus;
import io.github.hyuk.adsettlement.billing.support.BillingIntegrationTestSupport;
import io.github.hyuk.adsettlement.billing.support.BillingTestApplicationConfig;
import io.github.hyuk.adsettlement.billing.support.RefundBatchTestConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.batch.core.BatchStatus;
import org.springframework.batch.core.job.JobExecution;
import org.springframework.batch.core.job.parameters.JobParameters;
import org.springframework.batch.core.job.parameters.JobParametersBuilder;
import org.springframework.batch.core.step.StepExecution;
import org.springframework.batch.test.JobOperatorTestUtils;
import org.springframework.batch.test.JobRepositoryTestUtils;
import org.springframework.batch.test.context.SpringBatchTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

@SpringBatchTest
@SpringBootTest(
        classes = {BillingTestApplicationConfig.class, RefundBatchTestConfig.class},
        properties = {
                "spring.jpa.hibernate.ddl-auto=none",
                "spring.sql.init.mode=always",
                "spring.flyway.enabled=false",
                "spring.batch.job.enabled=false",
                "billing.reservation.expiration-duration=1",
                "billing.reservation.safety-multiplier=10",
                "billing.conversion.purchase-max-billing-count=5",
                "billing.refund.chunk-size=2",
                "billing.refund.max-attempts=3",
                // 락 대기로 멈추면 원인을 바로 볼 수 있도록 테스트에서만 대기 시간을 제한한다
                "spring.datasource.hikari.connection-init-sql=SET lock_timeout = '5s'"
        }
)
class RefundJobTest extends BillingIntegrationTestSupport {

    private static final Instant REQUEST_TIME = Instant.parse("2026-01-01T00:00:00Z");
    private static final Instant EXPIRED_AT = REQUEST_TIME.minusSeconds(60);

    private static final Long ADVERTISEMENT_ID = 100L;
    // 예산 복구가 항상 실패하는 광고 (매번 실패하는 예약용)
    private static final Long FAILING_ADVERTISEMENT_ID = 999L;
    private static final BigDecimal AMOUNT = new BigDecimal("250");

    // billing.refund.max-attempts와 같은 값
    private static final int MAX_REFUND_ATTEMPTS = 3;

    // 예산 복구에 전달되는 금액 (DB 컬럼이 NUMERIC(19, 3)이라 소수점 3자리로 읽힌다)
    private static final BigDecimal ONE_AMOUNT = new BigDecimal("250.000");
    private static final BigDecimal TWO_AMOUNTS = new BigDecimal("500.000");

    @Autowired
    private JobOperatorTestUtils jobOperatorTestUtils;

    @Autowired
    private JobRepositoryTestUtils jobRepositoryTestUtils;

    // 같은 requestTime으로 성공한 Job은 다시 실행할 수 없으므로, 테스트마다 실행 기록을 지운다
    @BeforeEach
    void removeJobExecutions() {
        jobRepositoryTestUtils.removeJobExecutions();
    }

    // ===== 정상 실행 =====

    @Test
    void 만료된_예약을_chunk로_나눠_모두_환불한다() throws Exception {

        // given
        List<UUID> ids = createExpiredReservations(5);

        // when
        JobResult result = runJob(REQUEST_TIME);

        // then
        assertEquals(BatchStatus.COMPLETED, result.status());

        // chunk-size=2이므로 2건, 2건, 1건으로 커밋된다
        StepExecution stepExecution = result.step();
        assertEquals(5, stepExecution.getReadCount());
        assertEquals(5, stepExecution.getWriteCount());
        assertEquals(3, stepExecution.getCommitCount());
        assertEquals(0, stepExecution.getRollbackCount());

        assertStatus(ids, ReservationStatus.REFUNDED);

        verify(advertisementQueryPort, times(2)).restore(ADVERTISEMENT_ID, TWO_AMOUNTS);
        verify(advertisementQueryPort, times(1)).restore(ADVERTISEMENT_ID, ONE_AMOUNT);
        verifyNoMoreInteractions(advertisementQueryPort);
    }

    @Test
    void 만료되지_않았거나_RESERVED가_아닌_예약은_건드리지_않는다() throws Exception {

        // given
        UUID expiredId = createReservation(ReservationStatus.RESERVED, EXPIRED_AT);
        UUID notExpiredId = createReservation(ReservationStatus.RESERVED, REQUEST_TIME.plusSeconds(60));
        UUID confirmedId = createReservation(ReservationStatus.CONFIRMED, EXPIRED_AT);

        // when
        JobResult result = runJob(REQUEST_TIME);

        // then
        assertEquals(BatchStatus.COMPLETED, result.status());
        assertEquals(1, result.step().getReadCount());

        assertStatus(List.of(expiredId), ReservationStatus.REFUNDED);
        assertStatus(List.of(notExpiredId), ReservationStatus.RESERVED);
        assertStatus(List.of(confirmedId), ReservationStatus.CONFIRMED);

        verify(advertisementQueryPort).restore(ADVERTISEMENT_ID, ONE_AMOUNT);
        verifyNoMoreInteractions(advertisementQueryPort);
    }

    @Test
    void 환불_대상이_없어도_정상_완료된다() throws Exception {

        // when
        JobResult result = runJob(REQUEST_TIME);

        // then
        assertEquals(BatchStatus.COMPLETED, result.status());
        assertEquals(0, result.step().getReadCount());
        verifyNoInteractions(advertisementQueryPort);
    }

    @Test
    void 다시_실행해도_이미_환불된_예약은_중복_환불하지_않는다() throws Exception {

        // given
        List<UUID> ids = createExpiredReservations(2);
        runJob(REQUEST_TIME);

        // when
        JobResult secondResult = runJob(REQUEST_TIME.plusSeconds(600));

        // then
        assertEquals(BatchStatus.COMPLETED, secondResult.status());
        assertEquals(0, secondResult.step().getReadCount());
        assertStatus(ids, ReservationStatus.REFUNDED);

        // 예산은 첫 실행에서 한 번만 복구된다
        verify(advertisementQueryPort).restore(ADVERTISEMENT_ID, TWO_AMOUNTS);
        verifyNoMoreInteractions(advertisementQueryPort);
    }

    // ===== 실패와 재처리 (skip) =====

    @Test
    void 묶음_환불이_한_번_실패해도_한_건씩_다시_처리해_모두_환불한다() throws Exception {

        // given
        List<UUID> ids = createExpiredReservations(5);
        // 두 번째 chunk의 묶음 복구(500)만 한 번 실패한다. 한 건씩 다시 처리할 때(250)는 성공한다
        failOnSecondRestore();

        // when
        JobResult result = runJob(REQUEST_TIME);

        // then
        // 잠깐의 실패라 건너뛴 예약 없이 Job이 끝난다
        assertEquals(BatchStatus.COMPLETED, result.status());
        assertEquals(5, result.step().getWriteCount());
        assertEquals(0, result.step().getWriteSkipCount());

        assertStatus(ids, ReservationStatus.REFUNDED);
        for (UUID id : ids) {
            assertRefundFailure(id, 0, false);
        }

        // 500: 1번째 chunk(성공) + 2번째 chunk(실패)
        // 250: 2번째 chunk를 한 건씩 다시 처리(2번) + 3번째 chunk(1건)
        verify(advertisementQueryPort, times(2)).restore(ADVERTISEMENT_ID, TWO_AMOUNTS);
        verify(advertisementQueryPort, times(3)).restore(ADVERTISEMENT_ID, ONE_AMOUNT);
        verifyNoMoreInteractions(advertisementQueryPort);
    }

    @Test
    void 매번_실패하는_예약이_있어도_같은_묶음의_나머지와_그_뒤의_예약은_환불된다() throws Exception {

        // given
        List<UUID> normalIds = createExpiredReservations(4);
        UUID failingId = createFailingReservation();

        // when
        JobResult result = runJob(REQUEST_TIME);

        // then
        assertEquals(BatchStatus.COMPLETED, result.status());
        assertEquals(1, result.step().getWriteSkipCount());

        assertStatus(normalIds, ReservationStatus.REFUNDED);

        // 실패한 예약만 RESERVED로 남고, 실패 횟수가 1 늘어난다. 아직 배치에서 빠지지 않는다
        assertStatus(List.of(failingId), ReservationStatus.RESERVED);
        assertRefundFailure(failingId, 1, false);
    }

    @Test
    void 최대_횟수만큼_실패한_예약은_RESERVED로_남고_refund_failed_at이_채워져_이후_배치에서_읽히지_않는다() throws Exception {

        // given
        UUID failingId = createFailingReservation();

        // when
        // 최대 횟수(3)만큼 실행한다
        for (int i = 0; i < MAX_REFUND_ATTEMPTS; i++) {
            runJob(REQUEST_TIME.plusSeconds(600L * i));
        }

        // then
        assertStatus(List.of(failingId), ReservationStatus.RESERVED);
        assertRefundFailure(failingId, MAX_REFUND_ATTEMPTS, true);

        // 다음 실행은 이 예약을 읽지 않는다
        JobResult nextResult = runJob(REQUEST_TIME.plusSeconds(600L * MAX_REFUND_ATTEMPTS));
        assertEquals(BatchStatus.COMPLETED, nextResult.status());
        assertEquals(0, nextResult.step().getReadCount());
    }

    @Test
    void 표시와_횟수를_되돌리면_다음_실행에서_환불된다() throws Exception {

        // given
        UUID failingId = createFailingReservation();

        for (int i = 0; i < MAX_REFUND_ATTEMPTS; i++) {
            runJob(REQUEST_TIME.plusSeconds(600L * i));
        }
        assertRefundFailure(failingId, MAX_REFUND_ATTEMPTS, true);

        // 사람이 원인을 고친 뒤 DB에서 표시와 횟수를 함께 되돌린다
        reset(advertisementQueryPort);
        jdbcTemplate.update(
                """
                UPDATE cpa_reservation
                SET refund_failed_at = NULL,
                    refund_attempt_count = 0
                WHERE reservation_id = ?
                """,
                failingId
        );

        // when
        JobResult result = runJob(REQUEST_TIME.plusSeconds(600L * MAX_REFUND_ATTEMPTS));

        // then
        assertEquals(BatchStatus.COMPLETED, result.status());
        assertStatus(List.of(failingId), ReservationStatus.REFUNDED);
        verify(advertisementQueryPort).restore(FAILING_ADVERTISEMENT_ID, ONE_AMOUNT);
    }

    @Test
    void 배치에서_뺀_예약에_전환이_오면_RESERVED_확정으로_과금된다() throws Exception {

        // given
        UUID failingId = createFailingReservation();

        for (int i = 0; i < MAX_REFUND_ATTEMPTS; i++) {
            runJob(REQUEST_TIME.plusSeconds(600L * i));
        }
        assertRefundFailure(failingId, MAX_REFUND_ATTEMPTS, true);
        when(advertisementQueryPort.deduct(eq(FAILING_ADVERTISEMENT_ID), any())).thenReturn(1);
        clearInvocations(advertisementQueryPort);

        UUID impressionId = jdbcTemplate.queryForObject(
                "SELECT impression_id FROM cpa_reservation WHERE reservation_id = ?",
                UUID.class,
                failingId
        );

        // when
        billingService.deductCpa(impressionId, createConversion(impressionId));

        // then
        // 상태는 RESERVED 그대로라 선차감한 금액을 뺀 나머지만 차감하고 확정된다
        assertStatus(List.of(failingId), ReservationStatus.CONFIRMED);
        assertEquals(
                1L,
                billingRepository.countByImpressionIdAndBillingType(impressionId, BillingType.CPA)
        );
        verify(advertisementQueryPort).deduct(
                eq(FAILING_ADVERTISEMENT_ID),
                argThat(amount -> amount.compareTo(CONVERSION_PRICE.subtract(AMOUNT)) == 0)
        );
    }

    // ===== 헬퍼 =====

    // RefundScheduler와 같은 형식(LocalDateTime, UTC)의 파라미터로 실행한다
    private JobResult runJob(Instant requestTime) throws Exception {
        JobParameters jobParameters = new JobParametersBuilder()
                .addJobParameter(
                        "requestTime",
                        LocalDateTime.ofInstant(requestTime, ZoneOffset.UTC),
                        LocalDateTime.class
                )
                .toJobParameters();

        JobExecution jobExecution = jobOperatorTestUtils.startJob(jobParameters);

        return new JobResult(
                jobExecution.getStatus(),
                jobExecution.getStepExecutions().iterator().next()
        );
    }

    // 두 번째 예산 복구(= 두 번째 chunk)만 실패하고 그 이후는 성공한다
    private void failOnSecondRestore() {
        doNothing()
                .doThrow(new IllegalStateException("예산 복구 실패"))
                .doNothing()
                .when(advertisementQueryPort).restore(ADVERTISEMENT_ID, TWO_AMOUNTS);
    }

    // @SpringBatchTest는 테스트 클래스에서 JobExecution, StepExecution을 반환하는 메서드를 찾아 자동으로 호출한다
    // 헬퍼 메서드가 여기에 걸리지 않도록 결과를 별도 타입으로 감싸서 반환한다
    private record JobResult(BatchStatus status, StepExecution step) {
    }

    private UUID createReservation(ReservationStatus status, Instant expiresAt) {
        return createReservation(ADVERTISEMENT_ID, AMOUNT, status, expiresAt);
    }

    /**
     * 환불할 때마다 예산 복구가 실패하는 예약을 만든다
     * - 광고를 따로 두고 그 광고의 복구만 항상 예외를 던지게 해, 이 예약이 든 묶음은 매번 실패한다
     */
    private UUID createFailingReservation() {
        doThrow(new IllegalStateException("예산 복구 실패"))
                .when(advertisementQueryPort).restore(eq(FAILING_ADVERTISEMENT_ID), any());

        return createReservation(FAILING_ADVERTISEMENT_ID, AMOUNT, ReservationStatus.RESERVED, EXPIRED_AT);
    }

    private void assertRefundFailure(UUID reservationId, int expectedAttemptCount, boolean expectedExcluded) {
        Integer attemptCount = jdbcTemplate.queryForObject(
                "SELECT refund_attempt_count FROM cpa_reservation WHERE reservation_id = ?",
                Integer.class,
                reservationId
        );
        Timestamp refundFailedAt = jdbcTemplate.queryForObject(
                "SELECT refund_failed_at FROM cpa_reservation WHERE reservation_id = ?",
                Timestamp.class,
                reservationId
        );

        assertEquals(expectedAttemptCount, attemptCount);
        assertEquals(expectedExcluded, refundFailedAt != null);
    }

    /**
     * 만료된 RESERVED 예약을 count건 만들고, 배치가 읽는 순서(PostgreSQL uuid 순서)로 정렬한 ID를 반환한다
     * - UUID.compareTo는 부호 있는 비교라 PostgreSQL과 순서가 다르므로 문자열로 비교한다
     */
    private List<UUID> createExpiredReservations(int count) {
        List<UUID> ids = new ArrayList<>();

        for (int i = 0; i < count; i++) {
            ids.add(createReservation(ReservationStatus.RESERVED, EXPIRED_AT));
        }

        ids.sort(Comparator.comparing(UUID::toString));

        return ids;
    }

    private void assertStatus(List<UUID> reservationIds, ReservationStatus expected) {
        for (UUID reservationId : reservationIds) {
            String status = jdbcTemplate.queryForObject(
                    "SELECT status FROM cpa_reservation WHERE reservation_id = ?",
                    String.class,
                    reservationId
            );

            assertEquals(expected.name(), status);
        }
    }
}
