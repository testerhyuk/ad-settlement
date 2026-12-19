package io.github.hyuk.adsettlement.billing.support;

import io.github.hyuk.adsettlement.billing.batch.RefundItemReader;
import io.github.hyuk.adsettlement.billing.batch.RefundItemWriter;
import io.github.hyuk.adsettlement.billing.batch.RefundJobConfig;
import io.github.hyuk.adsettlement.billing.batch.RefundJobListener;
import io.github.hyuk.adsettlement.billing.batch.RefundSkipListener;
import io.github.hyuk.adsettlement.billing.business.CpaReservationRefundService;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Import;

/**
 * 환불 배치 테스트용 추가 설정
 * - BillingTestApplicationConfig(공통 빈, 포트 mock)와 함께 사용한다
 *   예: @SpringBootTest(classes = {BillingTestApplicationConfig.class, RefundBatchTestConfig.class})
 * - RefundScheduler는 일부러 넣지 않는다. 넣으면 컨텍스트가 뜨자마자 스케줄러가 Job을 실행해 테스트 데이터를 건드린다
 * - 사용하는 테스트는 다음 프로퍼티를 함께 설정해야 한다
 *   - spring.batch.job.enabled=false : 컨텍스트 시작 시 Boot가 Job을 자동 실행하지 않도록
 *   - billing.refund.chunk-size      : Step 생성 시 chunk 크기로 사용
 *   - billing.refund.max-attempts    : 환불 실패 기록(RefundSkipListener)에서 배치에서 뺄 횟수로 사용
 */
@TestConfiguration
@Import({
        CpaReservationRefundService.class,
        RefundJobConfig.class,
        RefundItemReader.class,
        RefundItemWriter.class,
        RefundJobListener.class,
        RefundSkipListener.class
})
public class RefundBatchTestConfig {
}
