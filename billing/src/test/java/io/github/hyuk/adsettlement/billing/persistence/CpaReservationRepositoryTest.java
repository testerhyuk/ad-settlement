package io.github.hyuk.adsettlement.billing.persistence;

import io.github.hyuk.adsettlement.billing.persistence.enums.ReservationStatus;
import io.github.hyuk.adsettlement.billing.persistence.projection.ExpiredReservation;
import io.github.hyuk.adsettlement.billing.support.BillingIntegrationTestSupport;
import io.github.hyuk.adsettlement.billing.support.BillingTestApplicationConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Limit;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(
        classes = BillingTestApplicationConfig.class,
        properties = {
                "spring.jpa.hibernate.ddl-auto=none",
                "spring.sql.init.mode=always",
                "spring.flyway.enabled=false",
                "billing.reservation.expiration-duration=1",
                "billing.reservation.safety-multiplier=10",
                "billing.conversion.purchase-max-billing-count=5"
        }
)
class CpaReservationRepositoryTest extends BillingIntegrationTestSupport {

    private static final Instant REQUEST_TIME = Instant.parse("2026-01-01T00:00:00Z");
    private static final Instant EXPIRED_AT = REQUEST_TIME.minus(Duration.ofMinutes(1));
    private static final Instant NOT_EXPIRED_AT = REQUEST_TIME.plus(Duration.ofMinutes(1));

    // 첫 조회에 넣는 가장 작은 UUID
    private static final UUID FIRST_ID = new UUID(0L, 0L);

    private static final Long ADVERTISEMENT_ID = 100L;
    private static final BigDecimal AMOUNT = new BigDecimal("250");

    @Autowired
    private PlatformTransactionManager transactionManager;

    // ===== 환불 대상 조회 (findExpiredReservations): 조회 조건 =====

    @Test
    void 만료된_RESERVED_예약을_조회한다() {

        // given
        UUID reservationId = createReservation(ReservationStatus.RESERVED, EXPIRED_AT);

        // when
        List<ExpiredReservation> result = findExpired(FIRST_ID, 10);

        // then
        assertEquals(List.of(reservationId), idsOf(result));
    }

    @Test
    void 만료됐어도_CONFIRMED_예약은_조회하지_않는다() {

        // given
        createReservation(ReservationStatus.CONFIRMED, EXPIRED_AT);
        UUID reservedId = createReservation(ReservationStatus.RESERVED, EXPIRED_AT);

        // when
        List<ExpiredReservation> result = findExpired(FIRST_ID, 10);

        // then
        assertEquals(List.of(reservedId), idsOf(result));
    }

    @Test
    void 만료됐어도_REFUNDED_예약은_조회하지_않는다() {

        // given
        createReservation(ReservationStatus.REFUNDED, EXPIRED_AT);
        UUID reservedId = createReservation(ReservationStatus.RESERVED, EXPIRED_AT);

        // when
        List<ExpiredReservation> result = findExpired(FIRST_ID, 10);

        // then
        assertEquals(List.of(reservedId), idsOf(result));
    }

    @Test
    void 아직_만료되지_않은_RESERVED_예약은_조회하지_않는다() {

        // given
        createReservation(ReservationStatus.RESERVED, NOT_EXPIRED_AT);
        UUID expiredId = createReservation(ReservationStatus.RESERVED, EXPIRED_AT);

        // when
        List<ExpiredReservation> result = findExpired(FIRST_ID, 10);

        // then
        assertEquals(List.of(expiredId), idsOf(result));
    }

    @Test
    void 만료_시각이_기준_시각과_같은_예약은_조회하지_않는다() {

        // given
        createReservation(ReservationStatus.RESERVED, REQUEST_TIME);
        // DB가 저장하는 최소 단위(1마이크로초)만큼 이른 예약은 조회 대상이다
        UUID justExpiredId = createReservation(
                ReservationStatus.RESERVED,
                REQUEST_TIME.minusNanos(1_000)
        );

        // when
        List<ExpiredReservation> result = findExpired(FIRST_ID, 10);

        // then
        assertEquals(List.of(justExpiredId), idsOf(result));
    }

    @Test
    void 환불_대상이_없으면_빈_리스트를_반환한다() {

        // when
        List<ExpiredReservation> result = findExpired(FIRST_ID, 10);

        // then
        assertTrue(result.isEmpty());
    }

    // ===== 환불 대상 조회 (findExpiredReservations): 프로젝션 매핑 =====

    @Test
    void 조회_결과에_예약ID와_광고ID와_예약금액이_담긴다() {

        // given
        UUID reservationId = createReservation(
                777L,
                new BigDecimal("1234.567"),
                ReservationStatus.RESERVED,
                EXPIRED_AT
        );

        // when
        List<ExpiredReservation> result = findExpired(FIRST_ID, 10);

        // then
        assertEquals(
                List.of(new ExpiredReservation(reservationId, 777L, new BigDecimal("1234.567"))),
                result
        );
    }

    // ===== 환불 대상 조회 (findExpiredReservations): 정렬, limit, no-offset =====

    @Test
    void 예약ID_오름차순으로_조회한다() {

        // given
        List<UUID> sortedIds = createExpiredReservations(5);

        // when
        List<ExpiredReservation> result = findExpired(FIRST_ID, 10);

        // then
        assertEquals(sortedIds, idsOf(result));
    }

    @Test
    void limit_건수만큼만_조회한다() {

        // given
        List<UUID> sortedIds = createExpiredReservations(5);

        // when
        List<ExpiredReservation> result = findExpired(FIRST_ID, 2);

        // then
        assertEquals(sortedIds.subList(0, 2), idsOf(result));
    }

    @Test
    void 마지막_예약ID를_넘기면_그_다음_예약부터_조회한다() {

        // given
        List<UUID> sortedIds = createExpiredReservations(5);

        // when
        List<ExpiredReservation> result = findExpired(sortedIds.get(1), 10);

        // then
        // 넘긴 ID(두 번째 예약) 자체는 포함하지 않는다
        assertEquals(sortedIds.subList(2, 5), idsOf(result));
    }

    @Test
    void 마지막_예약ID를_이어가며_조회하면_누락과_중복_없이_모두_조회한다() {

        // given
        List<UUID> sortedIds = createExpiredReservations(5);

        // when
        List<ExpiredReservation> first = findExpired(FIRST_ID, 2);
        List<ExpiredReservation> second = findExpired(first.getLast().reservationId(), 2);
        List<ExpiredReservation> third = findExpired(second.getLast().reservationId(), 2);
        List<ExpiredReservation> last = findExpired(third.getLast().reservationId(), 2);

        // then
        List<UUID> readIds = new ArrayList<>();
        readIds.addAll(idsOf(first));
        readIds.addAll(idsOf(second));
        readIds.addAll(idsOf(third));

        assertEquals(sortedIds, readIds);
        assertTrue(last.isEmpty());
    }

    @Test
    void 앞서_읽은_예약이_환불돼도_다음_조회에서_누락이_없다() {

        // given
        List<UUID> sortedIds = createExpiredReservations(5);

        // when
        // 실제 배치처럼 읽은 예약을 REFUNDED로 바꾼 뒤 다음 조회를 한다
        List<ExpiredReservation> first = findExpired(FIRST_ID, 2);
        first.forEach(reservation -> refundIfReserved(reservation.reservationId(), REQUEST_TIME));
        List<ExpiredReservation> second = findExpired(first.getLast().reservationId(), 2);

        // then
        assertEquals(sortedIds.subList(2, 4), idsOf(second));
    }

    // ===== 조건부 환불 (refundIfReserved) =====

    @Test
    void RESERVED_예약이면_REFUNDED로_바꾸고_1을_반환한다() {

        // given
        UUID reservationId = createReservation(ReservationStatus.RESERVED, EXPIRED_AT);

        // when
        int updatedCount = refundIfReserved(reservationId, REQUEST_TIME);

        // then
        assertEquals(1, updatedCount);
        assertEquals("REFUNDED", findStatus(reservationId));
        assertEquals(REQUEST_TIME, findUpdatedAt(reservationId));
    }

    @Test
    void CONFIRMED_예약이면_바꾸지_않고_0을_반환한다() {

        // given
        UUID reservationId = createReservation(ReservationStatus.CONFIRMED, EXPIRED_AT);

        // when
        int updatedCount = refundIfReserved(reservationId, REQUEST_TIME);

        // then
        assertEquals(0, updatedCount);
        assertEquals("CONFIRMED", findStatus(reservationId));
        assertNull(findUpdatedAt(reservationId));
    }

    @Test
    void 이미_REFUNDED인_예약이면_바꾸지_않고_0을_반환한다() {

        // given
        UUID reservationId = createReservation(ReservationStatus.RESERVED, EXPIRED_AT);
        refundIfReserved(reservationId, REQUEST_TIME);

        // when
        int updatedCount = refundIfReserved(reservationId, REQUEST_TIME.plusSeconds(60));

        // then
        assertEquals(0, updatedCount);
        assertEquals("REFUNDED", findStatus(reservationId));
        // 첫 환불 시각이 유지된다
        assertEquals(REQUEST_TIME, findUpdatedAt(reservationId));
    }

    @Test
    void 존재하지_않는_예약이면_0을_반환한다() {

        // when
        int updatedCount = refundIfReserved(UUID.randomUUID(), REQUEST_TIME);

        // then
        assertEquals(0, updatedCount);
    }

    @Test
    void 대상이_아닌_RESERVED_예약은_바꾸지_않는다() {

        // given
        UUID targetId = createReservation(ReservationStatus.RESERVED, EXPIRED_AT);
        UUID otherId = createReservation(ReservationStatus.RESERVED, EXPIRED_AT);

        // when
        refundIfReserved(targetId, REQUEST_TIME);

        // then
        assertEquals("REFUNDED", findStatus(targetId));
        assertEquals("RESERVED", findStatus(otherId));
        assertNull(findUpdatedAt(otherId));
    }

    // ===== 헬퍼 =====

    private UUID createReservation(ReservationStatus status, Instant expiresAt) {
        return createReservation(ADVERTISEMENT_ID, AMOUNT, status, expiresAt);
    }

    /**
     * 만료된 RESERVED 예약을 count건 만들고, PostgreSQL 정렬 순서로 정렬한 ID를 반환한다
     * - UUID.compareTo는 부호 있는 비교라 PostgreSQL과 순서가 다르므로 문자열로 비교한다
     */
    private List<UUID> createExpiredReservations(int count) {
        List<UUID> ids = new ArrayList<>();

        for (int i = 0; i < count; i++) {
            ids.add(createReservation(ReservationStatus.RESERVED, EXPIRED_AT));
        }

        ids.sort(Comparator.comparing(UUID::toString));

        return ids;
    }

    private List<ExpiredReservation> findExpired(UUID lastReservationId, int limit) {
        return cpaReservationRepository.findExpiredReservations(
                REQUEST_TIME,
                lastReservationId,
                Limit.of(limit)
        );
    }

    // @Modifying 쿼리는 쓰기 트랜잭션이 필요하다 (운영에서는 서비스의 @Transactional 안에서 호출된다)
    private int refundIfReserved(UUID reservationId, Instant updatedAt) {
        return new TransactionTemplate(transactionManager).execute(
                status -> cpaReservationRepository.refundIfReserved(reservationId, updatedAt)
        );
    }

    private List<UUID> idsOf(List<ExpiredReservation> reservations) {
        return reservations.stream()
                .map(ExpiredReservation::reservationId)
                .toList();
    }

    private String findStatus(UUID reservationId) {
        return jdbcTemplate.queryForObject(
                "SELECT status FROM cpa_reservation WHERE reservation_id = ?",
                String.class,
                reservationId
        );
    }

    private Instant findUpdatedAt(UUID reservationId) {
        Timestamp updatedAt = jdbcTemplate.queryForObject(
                "SELECT updated_at FROM cpa_reservation WHERE reservation_id = ?",
                Timestamp.class,
                reservationId
        );

        return updatedAt == null ? null : updatedAt.toInstant();
    }
}
