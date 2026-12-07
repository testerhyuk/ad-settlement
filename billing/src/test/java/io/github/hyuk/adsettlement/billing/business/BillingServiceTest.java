package io.github.hyuk.adsettlement.billing.business;

import io.github.hyuk.adsettlement.billing.business.model.BillingDeductionInfo;
import io.github.hyuk.adsettlement.billing.exception.AdvertisementNotFoundException;
import io.github.hyuk.adsettlement.billing.persistence.enums.BillingType;
import io.github.hyuk.adsettlement.billing.persistence.enums.ReservationStatus;
import io.github.hyuk.adsettlement.billing.support.BillingIntegrationTestSupport;
import io.github.hyuk.adsettlement.billing.support.BillingTestApplicationConfig;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@SpringBootTest(
        classes = BillingTestApplicationConfig.class,
        properties = {
                "spring.jpa.hibernate.ddl-auto=none",
                "spring.sql.init.mode=always",
                "spring.flyway.enabled=false",
                "billing.reservation.expiration-duration=1"
        }
)
class BillingServiceTest extends BillingIntegrationTestSupport {

    @Test
    void 노출_과금과_CPA_예약을_저장하고_총_금액을_예산_차감에_전달한다() {

        // given
        TestFixture fixture = createFixture(1);
        var impression = fixture.impressions().getFirst();

        // when
        BillingDeductionInfo result = billingService.deduct(impression.impressionId());

        // then
        assertEquals(BillingType.CPM, result.billingType());

        assertEquals(
                0,
                result.billingAmount().compareTo(new BigDecimal("1.500"))
        );

        assertEquals(
                0,
                result.reservationAmount().compareTo(new BigDecimal("250"))
        );

        assertEquals(ReservationStatus.RESERVED, result.status());

        assertNotNull(result.billingId());
        assertNotNull(result.reservationId());
        assertNotNull(result.expiresAt());

        // 실제 DB 저장 건수
        assertEquals(1L, billingRepository.count());
        assertEquals(1L, cpaReservationRepository.count());

        // 총 차감액 검증
        verify(advertisementQueryPort).deduct(
                eq(fixture.advertisementId()),
                org.mockito.ArgumentMatchers.argThat(amount ->
                        amount.compareTo(new BigDecimal("251.500")) == 0
                )
        );

        // 예약 만료 시간 검증
        Timestamp billingCreatedAt = jdbcTemplate.queryForObject(
                """
                SELECT created_at
                FROM billing
                WHERE impression_id = ?
                  AND billing_type = 'CPM'
                """,
                Timestamp.class,
                impression.impressionId()
        );

        Timestamp reservationExpiresAt = jdbcTemplate.queryForObject(
                """
                SELECT expires_at
                FROM cpa_reservation
                WHERE impression_id = ?
                """,
                Timestamp.class,
                impression.impressionId()
        );

        assertEquals(
                billingCreatedAt.toInstant().plus(Duration.ofHours(1)),
                reservationExpiresAt.toInstant()
        );
    }

    @Test
    void 예산_차감_대상이_없으면_과금과_CPA_예약_저장도_롤백한다() {

        // given
        TestFixture fixture = createFixture(1);
        var impression = fixture.impressions().getFirst();

        when(advertisementQueryPort.deduct(
                eq(fixture.advertisementId()),
                any(BigDecimal.class)
        )).thenReturn(0);

        // when & then
        assertThrows(
                AdvertisementNotFoundException.class,
                () -> billingService.deduct(impression.impressionId())
        );

        // 앞서 저장한 과금과 예약도 롤백되어야 한다.
        assertEquals(0L, billingRepository.count());
        assertEquals(0L, cpaReservationRepository.count());
    }
}