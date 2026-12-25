package io.github.hyuk.adsettlement.billing.business;

import io.github.hyuk.adsettlement.billing.persistence.enums.ReservationStatus;
import io.github.hyuk.adsettlement.billing.business.model.ExpiredReservationInfo;
import io.github.hyuk.adsettlement.billing.support.BillingIntegrationTestSupport;
import io.github.hyuk.adsettlement.billing.support.BillingTestApplicationConfig;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;

@SpringBootTest(
        classes = {BillingTestApplicationConfig.class, CpaReservationRefundService.class},
        properties = {
                "spring.jpa.hibernate.ddl-auto=none",
                "spring.sql.init.mode=always",
                "spring.flyway.enabled=false",
                "billing.reservation.expiration-duration=1",
                "billing.reservation.safety-multiplier=10",
                "billing.conversion.purchase-max-billing-count=5"
        }
)
class CpaReservationRefundServiceTest extends BillingIntegrationTestSupport {

    private static final Long AD_A = 100L;
    private static final Long AD_B = 200L;

    private static final Instant EXPIRED_AT = Instant.parse("2026-01-01T00:00:00Z");

    @Autowired
    private CpaReservationRefundService refundService;

    // ===== 정상 환불 =====

    @Test
    void 예약을_REFUNDED로_바꾸고_예산을_복구한다() {

        // given
        ExpiredReservationInfo reservation = createExpired(AD_A, "250");

        // when
        int refundedCount = refundService.refund(List.of(reservation));

        // then
        assertEquals(1, refundedCount);
        assertEquals("REFUNDED", findStatus(reservation));
        verify(advertisementQueryPort).restore(AD_A, new BigDecimal("250"));
        verifyNoMoreInteractions(advertisementQueryPort);
    }

    @Test
    void 광고별로_금액을_합산해_광고당_한_번씩_광고ID_순서로_복구한다() {

        // given
        // 광고 ID 순서와 다르게 섞어서 넣는다
        ExpiredReservationInfo b1 = createExpired(AD_B, "500");
        ExpiredReservationInfo a1 = createExpired(AD_A, "250");
        ExpiredReservationInfo a2 = createExpired(AD_A, "300.5");

        // when
        int refundedCount = refundService.refund(List.of(b1, a1, a2));

        // then
        assertEquals(3, refundedCount);

        InOrder inOrder = inOrder(advertisementQueryPort);
        inOrder.verify(advertisementQueryPort).restore(AD_A, new BigDecimal("550.5"));
        inOrder.verify(advertisementQueryPort).restore(AD_B, new BigDecimal("500"));
        verifyNoMoreInteractions(advertisementQueryPort);
    }

    @Test
    void 빈_목록이면_예산을_복구하지_않고_0을_반환한다() {

        // when
        int refundedCount = refundService.refund(List.of());

        // then
        assertEquals(0, refundedCount);
        verifyNoInteractions(advertisementQueryPort);
    }

    // ===== 조회 후 상태가 바뀐 예약 =====

    @Test
    void 조회_후_CONFIRMED가_된_예약은_환불과_합산에서_제외한다() {

        // given
        ExpiredReservationInfo reserved = createExpired(AD_A, "250");
        ExpiredReservationInfo confirmed = createExpired(AD_A, "300");
        // 배치가 읽은 뒤 전환이 들어와 확정된 상황
        changeStatus(confirmed, ReservationStatus.CONFIRMED);

        // when
        int refundedCount = refundService.refund(List.of(reserved, confirmed));

        // then
        assertEquals(1, refundedCount);
        assertEquals("REFUNDED", findStatus(reserved));
        assertEquals("CONFIRMED", findStatus(confirmed));
        verify(advertisementQueryPort).restore(AD_A, new BigDecimal("250"));
        verifyNoMoreInteractions(advertisementQueryPort);
    }

    @Test
    void 환불_대상이_모두_CONFIRMED가_됐으면_예산을_복구하지_않는다() {

        // given
        ExpiredReservationInfo confirmed = createExpired(AD_A, "250");
        changeStatus(confirmed, ReservationStatus.CONFIRMED);

        // when
        int refundedCount = refundService.refund(List.of(confirmed));

        // then
        assertEquals(0, refundedCount);
        assertEquals("CONFIRMED", findStatus(confirmed));
        verifyNoInteractions(advertisementQueryPort);
    }

    @Test
    void 같은_예약을_두_번_환불해도_예산은_한_번만_복구한다() {

        // given
        List<ExpiredReservationInfo> reservations = List.of(createExpired(AD_A, "250"));

        // when
        int firstCount = refundService.refund(reservations);
        int secondCount = refundService.refund(reservations);

        // then
        assertEquals(1, firstCount);
        assertEquals(0, secondCount);
        verify(advertisementQueryPort).restore(AD_A, new BigDecimal("250"));
        verifyNoMoreInteractions(advertisementQueryPort);
    }

    // ===== 실패 시 롤백 =====

    @Test
    void 예산_복구가_하나라도_실패하면_모든_예약이_RESERVED로_롤백된다() {

        // given
        ExpiredReservationInfo a = createExpired(AD_A, "250");
        ExpiredReservationInfo b = createExpired(AD_B, "500");

        // 광고 A는 성공하고 광고 B에서 실패한다
        RuntimeException failure = new IllegalStateException("예산 복구 실패");
        doThrow(failure).when(advertisementQueryPort).restore(AD_B, new BigDecimal("500"));

        // when
        IllegalStateException thrown = assertThrows(
                IllegalStateException.class,
                () -> refundService.refund(List.of(a, b))
        );

        // then
        assertEquals(failure, thrown);
        verify(advertisementQueryPort).restore(AD_A, new BigDecimal("250"));
        assertEquals("RESERVED", findStatus(a));
        assertEquals("RESERVED", findStatus(b));
    }

    // ===== 헬퍼 =====

    /**
     * 만료된 RESERVED 예약을 DB에 만들고, 배치 Reader가 읽은 것과 같은 형태로 반환한다
     */
    private ExpiredReservationInfo createExpired(Long advertisementId, String amount) {
        BigDecimal reservationAmount = new BigDecimal(amount);
        UUID reservationId = createReservation(
                advertisementId,
                reservationAmount,
                ReservationStatus.RESERVED,
                EXPIRED_AT
        );

        return new ExpiredReservationInfo(reservationId, advertisementId, reservationAmount);
    }

    private void changeStatus(ExpiredReservationInfo reservation, ReservationStatus status) {
        jdbcTemplate.update(
                "UPDATE cpa_reservation SET status = ? WHERE reservation_id = ?",
                status.name(),
                reservation.reservationId()
        );
    }

    private String findStatus(ExpiredReservationInfo reservation) {
        return jdbcTemplate.queryForObject(
                "SELECT status FROM cpa_reservation WHERE reservation_id = ?",
                String.class,
                reservation.reservationId()
        );
    }
}
