package io.github.hyuk.adsettlement.billing.batch;

import lombok.extern.slf4j.Slf4j;
import org.springframework.batch.core.BatchStatus;
import org.springframework.batch.core.job.JobExecution;
import org.springframework.batch.core.job.parameters.JobParameter;
import org.springframework.batch.core.listener.JobExecutionListener;
import org.springframework.batch.core.step.StepExecution;
import org.springframework.stereotype.Component;

import java.time.Duration;

/**
 * 환불 배치 실행 결과 로그
 * - Job이 끝나면(성공이든 실패든) afterJob이 호출된다
 * - 실패: Job 이름, requestTime, 예외를 ERROR로 남긴다. 실패가 반복되는데 모르는 상황(예산이 계속 묶이는 상황)을 막기 위함
 * - 성공: Step별 읽은 건수, 쓴 건수, 커밋/롤백 횟수, 건너뛴 건수, 소요 시간을 INFO로 남긴다
 *   - 건너뛴 예약이 있어도 Job은 성공으로 끝나므로, 건너뛴 건수로 실패한 예약이 있었는지 확인한다
 */
@Slf4j
@Component
public class RefundJobListener implements JobExecutionListener {
    private static final String REQUEST_TIME = "requestTime";

    @Override
    public void afterJob(JobExecution jobExecution) {
        String jobName = jobExecution.getJobInstance().getJobName();
        Object requestTime = getRequestTime(jobExecution);

        if (jobExecution.getStatus() != BatchStatus.COMPLETED) {
            log.error(
                    "환불 배치 실패 job={}, requestTime={}, status={}, exitDescription={}",
                    jobName,
                    requestTime,
                    jobExecution.getStatus(),
                    jobExecution.getExitStatus().getExitDescription()
            );

            // 예외 스택트레이스까지 남긴다
            for (Throwable failure : jobExecution.getAllFailureExceptions()) {
                log.error("환불 배치 실패 원인 job={}, requestTime={}", jobName, requestTime, failure);
            }
            return;
        }

        for (StepExecution stepExecution : jobExecution.getStepExecutions()) {
            log.info(
                    "환불 배치 완료 job={}, step={}, requestTime={}, read={}, write={}, commit={}, rollback={}, skip={}, elapsedMs={}",
                    jobName,
                    stepExecution.getStepName(),
                    requestTime,
                    stepExecution.getReadCount(),
                    stepExecution.getWriteCount(),
                    stepExecution.getCommitCount(),
                    stepExecution.getRollbackCount(),
                    stepExecution.getWriteSkipCount(),
                    elapsedMillis(stepExecution)
            );
        }
    }

    private Object getRequestTime(JobExecution jobExecution) {
        JobParameter<?> parameter = jobExecution.getJobParameters().getParameter(REQUEST_TIME);

        return parameter == null ? null : parameter.value();
    }

    private Long elapsedMillis(StepExecution stepExecution) {
        if (stepExecution.getStartTime() == null || stepExecution.getEndTime() == null) return null;

        return Duration.between(stepExecution.getStartTime(), stepExecution.getEndTime()).toMillis();
    }
}
