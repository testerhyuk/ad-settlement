package io.github.hyuk.adsettlement.billing.batch;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.parameters.JobParameters;
import org.springframework.batch.core.job.parameters.JobParametersBuilder;
import org.springframework.batch.core.launch.JobOperator;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

/**
 * 환불 배치 실행 스케줄러
 * - 이전 실행이 끝난 뒤 billing.refund.fixed-delay(10분)가 지나면 다시 실행한다. 같은 서버 안에서는 실행이 겹치지 않는다
 * - 실행할 때마다 현재 시각을 requestTime 파라미터로 넣는다
 *   - 한 실행의 처리 범위가 시작 시점에 고정된다 (expires_at < requestTime)
 *   - 실행마다 파라미터가 달라 매번 새 JobInstance가 되므로, 이전 실행이 성공했어도 다시 실행할 수 있다
 * - 앱이 시작되면 바로 한 번 실행된다. 서버가 꺼져 있던 동안 만료된 예약이 시작 직후 환불된다
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RefundScheduler {
    private final JobOperator jobOperator;
    private final Job cpaReservationRefundJob;

    @Scheduled(fixedDelayString = "${billing.refund.fixed-delay}")
    public void runRefundJob() {
        // Batch 6.0.6 기본 파라미터 변환기가 Instant를 지원하지 않아 LocalDateTime(UTC)으로 넣는다
        LocalDateTime requestTime = LocalDateTime.now(ZoneOffset.UTC);

        JobParameters jobParameters = new JobParametersBuilder()
                .addJobParameter("requestTime", requestTime, LocalDateTime.class)
                .toJobParameters();

        try {
            // 동기 실행: Job이 끝날 때까지 기다린 뒤 반환한다. 그래서 fixedDelay가 "끝난 시각 기준"으로 동작한다
            jobOperator.start(cpaReservationRefundJob, jobParameters);
        } catch (Exception e) {
            // Job 실행 자체를 시작하지 못한 경우 (DB 연결 실패, 같은 파라미터의 Job이 이미 실행 중 등)
            // Job 실행 중 실패는 예외로 나오지 않고 FAILED 상태로 끝나며, RefundJobListener가 로그를 남긴다
            log.error("환불 배치 실행 실패 requestTime={}", requestTime, e);
        }
    }
}
