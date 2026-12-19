package io.github.hyuk.adsettlement.billing.implement;

import io.github.hyuk.adsettlement.billing.exception.ReservationStatusUpdatedFailedException;
import io.github.hyuk.adsettlement.billing.persistence.CpaReservationRepository;
import io.github.hyuk.adsettlement.billing.persistence.enums.ReservationStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class CpaReservationUpdater {
    private final CpaReservationRepository cpaReservationRepository;

    public void confirm(UUID reservationId) {
        boolean confirmed = cpaReservationRepository.updateStatus(
                reservationId,
                ReservationStatus.CONFIRMED,
                Instant.now()
        ) == 1;

        if (!confirmed) {
            throw new ReservationStatusUpdatedFailedException(
                    "ReservationStatus 상태 변경이 실패했습니다."
                    + " reservationId: " + reservationId
            );
        }
    }

    // 환불 배치용 조건부 환불 (RESERVED -> REFUNDED)
    // - true: 이번 호출이 환불했다 → 예산을 복구해야 한다
    // - false: 그 사이 CONFIRMED가 됐거나 이미 환불됐다 → 건너뛴다
    public boolean refundIfReserved(UUID reservationId) {
        return cpaReservationRepository.refundIfReserved(
                reservationId,
                Instant.now()
        ) == 1;
    }

    // 환불 실패 기록
    // - 실패 횟수 +1
    // - exhausted(최대 횟수 도달)면 refundFailedAt에 현재 시각을 넣어 이후 배치에서 빼고, 아니면 null로 둔다
    public void recordRefundFailure(UUID reservationId, boolean exhausted) {
        Instant now = Instant.now();
        Instant refundFailedAt = exhausted ? now : null;

        boolean recorded = cpaReservationRepository.recordRefundFailure(
                reservationId,
                refundFailedAt,
                now
        ) == 1;

        if (!recorded) {
            throw new ReservationStatusUpdatedFailedException(
                    "환불 실패 기록에 실패했습니다."
                            + " reservationId: " + reservationId
            );
        }
    }
}
