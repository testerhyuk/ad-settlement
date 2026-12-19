package io.github.hyuk.adsettlement.billing.batch;

import io.github.hyuk.adsettlement.billing.business.CpaReservationRefundService;
import io.github.hyuk.adsettlement.billing.business.model.ExpiredReservationInfo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.batch.infrastructure.item.Chunk;
import org.springframework.batch.infrastructure.item.ItemWriter;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 환불 배치 Writer
 * - Reader가 읽은 예약을 chunk(최대 chunkSize건) 단위로 받아 환불 서비스에 넘긴다
 * - 환불 로직은 business 계층(CpaReservationRefundService)에 있고, Writer는 호출만 한다
 * - write()는 chunk 트랜잭션 안에서 호출되므로, 환불 서비스의 상태 변경과 예산 복구가 이 트랜잭션으로 함께 커밋/롤백된다
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RefundItemWriter implements ItemWriter<ExpiredReservationInfo> {
    private final CpaReservationRefundService cpaReservationRefundService;

    @Override
    public void write(Chunk<? extends ExpiredReservationInfo> chunk) {
        List<ExpiredReservationInfo> reservations = List.copyOf(chunk.getItems());

        int refundedCount = cpaReservationRefundService.refund(reservations);

        // 대상 수와 환불 수가 다르면, 읽은 뒤 전환으로 CONFIRMED가 됐거나 이미 환불된 예약이 있었다는 뜻이다
        log.debug("CPA 예약 환불 chunk 처리 target={}, refunded={}", reservations.size(), refundedCount);
    }
}
