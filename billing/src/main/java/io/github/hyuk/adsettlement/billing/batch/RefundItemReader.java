package io.github.hyuk.adsettlement.billing.batch;

import io.github.hyuk.adsettlement.billing.business.CpaReservationRefundService;
import io.github.hyuk.adsettlement.billing.business.model.ExpiredReservationInfo;
import io.github.hyuk.adsettlement.billing.business.properties.BillingProperties;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.infrastructure.item.ItemReader;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.UUID;

/**
 * 환불 배치 Reader (no-offset)
 * - Step이 read()를 반복 호출해 예약을 한 건씩 받아간다. null을 반환하면 읽을 대상이 끝난 것으로 보고 Step을 마친다
 * - 내부 버퍼가 비면 마지막으로 읽은 reservation_id 다음부터 chunkSize만큼 조회해 채운다
 * - @StepScope: Step 실행마다 새로 만들어진다. 버퍼와 lastReservationId가 이전 실행에서 이어지지 않고,
 *   실행 시점의 JobParameter(requestTime)를 주입받을 수 있다
 */
@Component
@StepScope
public class RefundItemReader implements ItemReader<ExpiredReservationInfo> {
    // PostgreSQL uuid 비교 기준 가장 작은 값. 첫 조회의 시작점으로 쓴다
    private static final UUID MIN_RESERVATION_ID = new UUID(0L, 0L);

    private final CpaReservationRefundService cpaReservationRefundService;
    private final Instant requestTime;
    private final int fetchSize;

    private final Deque<ExpiredReservationInfo> buffer = new ArrayDeque<>();
    private UUID lastReservationId = MIN_RESERVATION_ID;
    private boolean exhausted = false;

    public RefundItemReader(
            CpaReservationRefundService cpaReservationRefundService,
            BillingProperties billingProperties,
            @Value("#{jobParameters['requestTime']}") LocalDateTime requestTime
    ) {
        this.cpaReservationRefundService = cpaReservationRefundService;
        this.requestTime = requestTime.toInstant(ZoneOffset.UTC);
        this.fetchSize = billingProperties.refund().chunkSize();
    }

    @Override
    public ExpiredReservationInfo read() {
        if (buffer.isEmpty()) {
            fetchNext();
        }

        // 버퍼가 비어 있으면 null → Step 종료
        return buffer.poll();
    }

    private void fetchNext() {
        // 직전 조회가 fetchSize보다 적게 왔으면 더 읽을 대상이 없으므로 조회하지 않는다
        if (exhausted) return;

        List<ExpiredReservationInfo> reservations = cpaReservationRefundService.findExpiredReservations(
                requestTime,
                lastReservationId,
                fetchSize
        );

        if (reservations.size() < fetchSize) {
            exhausted = true;
        }

        if (reservations.isEmpty()) return;

        buffer.addAll(reservations);
        lastReservationId = reservations.getLast().reservationId();
    }
}
