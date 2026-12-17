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
 * - retry, skip은 쓰지 않는다. 예외가 나면 해당 chunk만 롤백되고 Job은 FAILED가 되며, 남은 예약은 다음 실행이 처리한다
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
            BillingProperties billingProperties
    ) {
        return new StepBuilder(STEP_NAME, jobRepository)
                .<ExpiredReservationInfo, ExpiredReservationInfo>chunk(billingProperties.refund().chunkSize())
                .transactionManager(transactionManager)
                .reader(refundItemReader)
                .writer(refundItemWriter)
                .build();
    }
}
