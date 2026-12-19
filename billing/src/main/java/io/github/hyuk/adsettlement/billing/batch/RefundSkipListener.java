package io.github.hyuk.adsettlement.billing.batch;

import io.github.hyuk.adsettlement.billing.business.CpaReservationRefundService;
import io.github.hyuk.adsettlement.billing.business.model.ExpiredReservationInfo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.batch.core.listener.SkipListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.UUID;

/**
 * 환불 배치에서 건너뛴 예약의 실패 횟수를 기록한다
 * - onSkipInWrite는 실패한 예약의 트랜잭션이 롤백되기 전에 호출된다
 *   이 트랜잭션은 refundIfReserved로 예약 행을 잠그고 있어서, 여기서 바로 새 트랜잭션으로 기록하면
 *   같은 행의 락을 기다리며 멈춘다 (바깥 트랜잭션은 이 리스너가 끝나야 롤백된다)
 * - 그래서 롤백이 끝나 락이 풀린 뒤(afterCompletion)에 기록한다
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class RefundSkipListener implements SkipListener<ExpiredReservationInfo, ExpiredReservationInfo> {
    private final CpaReservationRefundService cpaReservationRefundService;

    @Override
    public void onSkipInWrite(ExpiredReservationInfo reservationInfo, Throwable throwable) {
        UUID reservationId = reservationInfo.reservationId();
        String errorMessage = throwable.getMessage();

        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            recordRefundFailure(reservationId, errorMessage);
            return;
        }

        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                recordRefundFailure(reservationId, errorMessage);
            }
        });
    }

    private void recordRefundFailure(UUID reservationId, String errorMessage) {
        try {
            cpaReservationRefundService.recordRefundFailure(reservationId, errorMessage);
        } catch (Exception e) {
            // 기록이 실패해도 예약은 RESERVED로 남아 다음 실행이 다시 시도한다
            log.error("전환 과금 예약 환불 실패 기록 실패. reservationId={}", reservationId, e);
        }
    }
}
