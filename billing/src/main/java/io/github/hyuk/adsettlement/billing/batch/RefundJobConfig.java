package io.github.hyuk.adsettlement.billing.batch;

import io.github.hyuk.adsettlement.billing.business.model.ExpiredReservationInfo;
import io.github.hyuk.adsettlement.billing.business.properties.BillingProperties;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.Step;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.transaction.PlatformTransactionManager;

/**
 * CPA 예약 환불 배치의 Job / Step 정의
 *
 * cpaReservationRefundJob
 *  └ cpaReservationRefundStep (chunk 방식)
 *      RefundItemReader → (chunkSize건씩 묶음) → RefundItemWriter → 커밋
 *
 * - skip을 쓴다. 묶음 쓰기가 실패하면 그 묶음을 한 건씩 다시 처리해, 실패한 예약만 건너뛰고 나머지는 환불한다
 *   - 건너뛴 예약은 RefundSkipListener가 실패 횟수를 기록한다. 최대 횟수에 닿으면 이후 배치에서 읽지 않는다
 *   - 예약이 건너뛰어져도 Job은 COMPLETED로 끝난다
 * - 실행 결과는 RefundJobListener가 로그로 남긴다
 * - @EnableScheduling: @Scheduled 메서드(RefundScheduler)가 실제로 주기 실행되도록 스케줄링 기능을 켠다
 */
@Configuration
@EnableScheduling
public class RefundJobConfig {
    public static final String JOB_NAME = "cpaReservationRefundJob";
    private static final String STEP_NAME = "cpaReservationRefundStep";

    @Bean
    public Job cpaReservationRefundJob(
            JobRepository jobRepository,
            Step cpaReservationRefundStep,
            RefundJobListener refundJobListener
    ) {
        return new JobBuilder(JOB_NAME, jobRepository)
                .listener(refundJobListener)
                .start(cpaReservationRefundStep)
                .build();
    }

    @Bean
    public Step cpaReservationRefundStep(
            JobRepository jobRepository,
            PlatformTransactionManager transactionManager,
            RefundItemReader refundItemReader,
            RefundItemWriter refundItemWriter,
            RefundSkipListener refundSkipListener,
            BillingProperties billingProperties
    ) {
        return new StepBuilder(STEP_NAME, jobRepository)
                .<ExpiredReservationInfo, ExpiredReservationInfo>chunk(billingProperties.refund().chunkSize())
                .transactionManager(transactionManager)
                .reader(refundItemReader)
                .writer(refundItemWriter)
                .faultTolerant()
                .skip(Exception.class)
                .skipLimit(Long.MAX_VALUE)
                .skipListener(refundSkipListener)
                .build();
    }
}
