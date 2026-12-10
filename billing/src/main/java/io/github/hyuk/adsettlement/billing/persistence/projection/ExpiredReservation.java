package io.github.hyuk.adsettlement.billing.persistence.projection;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * 환불 배치 대상 조회 결과
 * - 만료된 RESERVED 예약에서 환불에 필요한 값만 담는다
 * - 엔티티로 읽지 않아 영속성 컨텍스트에 쌓이지 않는다
 */
public record ExpiredReservation(
        UUID reservationId,
        Long advertisementId,
        BigDecimal reservationAmount
) {
}
