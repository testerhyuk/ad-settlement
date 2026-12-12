package io.github.hyuk.adsettlement.billing.batch;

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
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;

@SpringBatchTest
@SpringBootTest(
        classes = {BillingTestApplicationConfig.class, RefundBatchTestConfig.class},
        properties = {
                "spring.jpa.hibernate.ddl-auto=none",
                "spring.sql.init.mode=always",
                "spring.flyway.enabled=false",
                "spring.batch.job.enabled=false",
                "billing.reservation.expiration-duration=1",
                "billing.conversion.purchase-max-billing-count=5",
                "billing.refund.chunk-size=2"
        }
)
class RefundJobTest extends BillingIntegrationTestSupport {

    private static final Instant REQUEST_TIME = Instant.parse("2026-01-01T00:00:00Z");
    private static final Instant EXPIRED_AT = REQUEST_TIME.minusSeconds(60);

    private static final Long ADVERTISEMENT_ID = 100L;
    private static final BigDecimal AMOUNT = new BigDecimal("250");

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

    // ===== 실패와 재처리 =====

    @Test
    void chunk가_실패하면_해당_chunk만_롤백되고_Job은_FAILED가_된다() throws Exception {

        // given
        List<UUID> ids = createExpiredReservations(5);
        failOnSecondRestore();

        // when
        JobResult result = runJob(REQUEST_TIME);

        // then
        assertEquals(BatchStatus.FAILED, result.status());
        assertEquals(1, result.step().getRollbackCount());

        // 첫 번째 chunk는 이미 커밋됐으므로 환불이 유지된다
        assertStatus(ids.subList(0, 2), ReservationStatus.REFUNDED);
        // 두 번째 chunk는 롤백되고, 세 번째 chunk는 실행되지 않는다
        assertStatus(ids.subList(2, 5), ReservationStatus.RESERVED);
    }

    @Test
    void 실패한_뒤_다음_실행이_남은_예약을_환불한다() throws Exception {

        // given
        List<UUID> ids = createExpiredReservations(5);
        failOnSecondRestore();
        JobResult failedResult = runJob(REQUEST_TIME);
        assertEquals(BatchStatus.FAILED, failedResult.status());

        // when
        // 스케줄러의 다음 실행처럼 새로운 requestTime으로 실행한다
        JobResult nextResult = runJob(REQUEST_TIME.plusSeconds(600));

        // then
        assertEquals(BatchStatus.COMPLETED, nextResult.status());
        // 첫 실행에서 환불된 2건을 뺀 3건만 처리한다
        assertEquals(3, nextResult.step().getReadCount());
        assertStatus(ids, ReservationStatus.REFUNDED);

        // 500 복구 3번 = 첫 실행 1번째 chunk(성공) + 2번째 chunk(실패) + 다음 실행 1번째 chunk(성공)
        verify(advertisementQueryPort, times(3)).restore(ADVERTISEMENT_ID, TWO_AMOUNTS);
        verify(advertisementQueryPort, times(1)).restore(ADVERTISEMENT_ID, ONE_AMOUNT);
        verifyNoMoreInteractions(advertisementQueryPort);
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
