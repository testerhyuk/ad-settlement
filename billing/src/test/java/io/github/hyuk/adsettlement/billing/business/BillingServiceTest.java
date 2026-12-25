package io.github.hyuk.adsettlement.billing.business;

import io.github.hyuk.adsettlement.billing.business.model.AdSelectionInfo;
import io.github.hyuk.adsettlement.billing.exception.AdvertisementTypeMismatchException;
import io.github.hyuk.adsettlement.billing.exception.AdvertisementNotFoundException;
import io.github.hyuk.adsettlement.billing.exception.CpaReservationNotFoundException;
import io.github.hyuk.adsettlement.billing.persistence.Billing;
import io.github.hyuk.adsettlement.billing.persistence.CpaReservation;
import io.github.hyuk.adsettlement.billing.persistence.enums.AdvertisementType;
import io.github.hyuk.adsettlement.billing.persistence.enums.BillingType;
import io.github.hyuk.adsettlement.billing.persistence.enums.ReservationStatus;
import io.github.hyuk.adsettlement.billing.support.BillingIntegrationTestSupport;
import io.github.hyuk.adsettlement.billing.support.BillingTestApplicationConfig;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Duration;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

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
class BillingServiceTest extends BillingIntegrationTestSupport {

    // 환불 전 전환에서 추가로 빼는 돈 = 전환 단가 - 노출 때 미리 뺀 돈
    private static final BigDecimal REMAINING_AMOUNT = CONVERSION_PRICE.subtract(RESERVATION_AMOUNT);

    private static final int PURCHASE_MAX_BILLING_COUNT = 5;

    // ===== 노출 과금 (deduct) =====

    @Test
    void 노출_과금과_CPA_예약을_저장하고_총_금액을_예산_차감에_전달한다() {

        // given
        TestFixture fixture = createFixture(1);
        var impression = fixture.impressions().getFirst();

        // when
        billingService.deductCpm(impression.impressionId());

        // then
        // 실제 DB 저장 건수
        assertEquals(1L, billingRepository.count());
        assertEquals(1L, cpaReservationRepository.count());

        // CPM 과금 내역 검증
        Billing billing = billingRepository.findAll().getFirst();

        assertEquals(BillingType.CPM, billing.getBillingType());
        assertEquals(fixture.advertisementId(), billing.getAdvertisementId());
        assertEquals(
                0,
                billing.getBillingAmount().compareTo(new BigDecimal("1.500"))
        );

        // CPA 예약 검증
        CpaReservation reservation = cpaReservationRepository.findAll().getFirst();

        assertEquals(ReservationStatus.RESERVED, reservation.getStatus());
        // 선정 시점의 광고 ID와 광고 타입이 스냅샷으로 저장된다
        assertEquals(fixture.advertisementId(), reservation.getAdvertisementId());
        assertEquals(AdvertisementType.SIGN_UP, reservation.getAdvertisementType());
        assertEquals(
                0,
                reservation.getReservationAmount().compareTo(RESERVATION_AMOUNT)
        );
        // 전환 때 청구할 돈은 미리 뺀 돈과 따로 저장된다
        assertEquals(
                0,
                reservation.getConversionPrice().compareTo(CONVERSION_PRICE)
        );
        assertNotNull(reservation.getExpiresAt());

        // 총 차감액 검증 (CPM + 선차감 금액)
        verify(advertisementQueryPort).deduct(
                eq(fixture.advertisementId()),
                argThat(amount ->
                        amount.compareTo(new BigDecimal("5.500")) == 0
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

    @ParameterizedTest
    @CsvSource({
            // 전환 단가, 예상 전환 수, 선차감 금액
            "10000, 0.04,  4",
            "10000, 0.08,  8",
            "10000, 0.104, 10.4",
            // 소수 셋째 자리까지 올린다. 아주 작은 금액도 0원이 되지 않는다
            "1,     0.04,  0.001",
            "1234,  0.104, 1.284"
    })
    void 선차감_금액은_전환_단가에_예상_전환_수와_안전_배수를_곱해_소수_셋째_자리까지_올린다(
            BigDecimal conversionPrice,
            BigDecimal expectedConversions,
            BigDecimal expectedReservationAmount
    ) {

        // given
        TestFixture fixture = createFixture(1);
        var impression = fixture.impressions().getFirst();

        when(adSelectionQueryPort.getAdSelection(impression.adSelectionId()))
                .thenReturn(new AdSelectionInfo(
                        impression.adSelectionId(),
                        fixture.advertisementId(),
                        "SIGN_UP",
                        new BigDecimal("1500"),
                        conversionPrice,
                        expectedConversions
                ));

        // when
        billingService.deductCpm(impression.impressionId());

        // then
        CpaReservation reservation = reservation(impression.impressionId());

        assertEquals(0, reservation.getReservationAmount().compareTo(expectedReservationAmount));
        assertEquals(0, reservation.getConversionPrice().compareTo(conversionPrice));
        verifyDeducted(fixture, new BigDecimal("1.5").add(expectedReservationAmount), 1);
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
                () -> billingService.deductCpm(impression.impressionId())
        );

        // 앞서 저장한 과금과 예약도 롤백되어야 한다.
        assertEquals(0L, billingRepository.count());
        assertEquals(0L, cpaReservationRepository.count());
    }

    @Test
    void 정의되지_않은_광고_타입이면_예외가_발생하고_과금과_CPA_예약_저장도_롤백한다() {

        // given
        TestFixture fixture = createFixture(1, "UNKNOWN");
        var impression = fixture.impressions().getFirst();

        // when & then
        assertThrows(
                AdvertisementTypeMismatchException.class,
                () -> billingService.deductCpm(impression.impressionId())
        );

        // 광고 타입 변환 전에 저장한 CPM 과금도 롤백되어야 한다
        assertEquals(0L, billingRepository.count());
        assertEquals(0L, cpaReservationRepository.count());
        verify(advertisementQueryPort, never()).deduct(any(), any());
    }

    // ===== 전환 과금 (deductCpa) =====

    @Test
    void RESERVED_상태에서_전환되면_나머지만_차감하고_CPA_과금하고_CONFIRMED로_바꾼다() {

        // given
        TestFixture fixture = createFixture(1, "SIGN_UP");
        UUID impressionId = fixture.impressions().getFirst().impressionId();

        billingService.deductCpm(impressionId);
        clearInvocations(advertisementQueryPort);

        UUID conversionId = createConversion(impressionId);

        // when
        billingService.deductCpa(impressionId, conversionId);

        // then
        // 노출 때 미리 뺀 돈을 제외한 나머지만 차감하고, 과금 내역에는 전환 단가를 남긴다
        verifyDeducted(fixture, REMAINING_AMOUNT, 1);
        verifyNoMoreInteractions(advertisementQueryPort);

        assertCpaBilling(impressionId, conversionId);
        assertEquals(1L, countCpaBillings(impressionId));
        assertEquals(ReservationStatus.CONFIRMED, reservationStatus(impressionId));
    }

    @Test
    void 전환_단가_전액을_선차감한_예약은_전환되어도_예산을_차감하지_않는다() {

        // given
        // conversion_price 컬럼이 생기기 전의 예약은 두 금액이 같다
        TestFixture fixture = createFixture(1, "SIGN_UP");
        UUID impressionId = fixture.impressions().getFirst().impressionId();

        billingService.deductCpm(impressionId);
        clearInvocations(advertisementQueryPort);
        jdbcTemplate.update(
                "UPDATE cpa_reservation SET reservation_amount = conversion_price WHERE impression_id = ?",
                impressionId
        );

        UUID conversionId = createConversion(impressionId);

        // when
        billingService.deductCpa(impressionId, conversionId);

        // then
        verify(advertisementQueryPort, never()).deduct(any(), any());
        assertCpaBilling(impressionId, conversionId);
        assertEquals(ReservationStatus.CONFIRMED, reservationStatus(impressionId));
    }

    @Test
    void RESERVED_상태에서_나머지를_차감할_광고가_없으면_예외가_발생하고_과금하지_않는다() {

        // given
        TestFixture fixture = createFixture(1, "SIGN_UP");
        UUID impressionId = fixture.impressions().getFirst().impressionId();

        billingService.deductCpm(impressionId);
        when(advertisementQueryPort.deduct(
                eq(fixture.advertisementId()),
                any(BigDecimal.class)
        )).thenReturn(0);

        UUID conversionId = createConversion(impressionId);

        // when & then
        assertThrows(
                AdvertisementNotFoundException.class,
                () -> billingService.deductCpa(impressionId, conversionId)
        );

        assertEquals(0L, countCpaBillings(impressionId));
        assertEquals(ReservationStatus.RESERVED, reservationStatus(impressionId));
    }

    @Test
    void REFUNDED_상태에서_전환되면_예산을_다시_차감하고_CPA_과금하고_CONFIRMED로_바꾼다() {

        // given
        TestFixture fixture = createFixture(1, "SIGN_UP");
        UUID impressionId = fixture.impressions().getFirst().impressionId();

        billingService.deductCpm(impressionId);
        clearInvocations(advertisementQueryPort);

        // 환불 배치가 처리한 상태로 만든다
        updateReservationStatus(impressionId, ReservationStatus.REFUNDED);

        UUID conversionId = createConversion(impressionId);

        // when
        billingService.deductCpa(impressionId, conversionId);

        // then
        verifyConversionPriceDeducted(fixture, 1);

        assertCpaBilling(impressionId, conversionId);
        assertEquals(1L, countCpaBillings(impressionId));
        assertEquals(ReservationStatus.CONFIRMED, reservationStatus(impressionId));
    }

    @Test
    void REFUNDED_상태에서_전환된_후_SIGN_UP_전환이_다시_오면_과금하지_않는다() {

        // given
        TestFixture fixture = createFixture(1, "SIGN_UP");
        UUID impressionId = fixture.impressions().getFirst().impressionId();

        billingService.deductCpm(impressionId);
        updateReservationStatus(impressionId, ReservationStatus.REFUNDED);

        billingService.deductCpa(impressionId, createConversion(impressionId));
        clearInvocations(advertisementQueryPort);

        // when
        billingService.deductCpa(impressionId, createConversion(impressionId));

        // then
        // REFUNDED에서 과금한 뒤 CONFIRMED가 되었으므로 두 번째 전환은 과금되지 않는다
        verify(advertisementQueryPort, never()).deduct(any(), any());
        assertEquals(1L, countCpaBillings(impressionId));
    }

    @Test
    void CONFIRMED_상태에서_SIGN_UP_전환이_다시_오면_아무것도_하지_않는다() {
        assertOnlyFirstConversionBilled("SIGN_UP");
    }

    @Test
    void CONFIRMED_상태에서_LEAD_전환이_다시_오면_아무것도_하지_않는다() {
        assertOnlyFirstConversionBilled("LEAD");
    }

    @Test
    void PURCHASE는_최대_과금_횟수까지만_과금하고_이후_전환은_과금하지_않는다() {

        // given
        TestFixture fixture = createFixture(1, "PURCHASE");
        UUID impressionId = fixture.impressions().getFirst().impressionId();

        billingService.deductCpm(impressionId);
        clearInvocations(advertisementQueryPort);

        // when
        // 최대 과금 횟수보다 2번 더 전환시킨다
        for (int i = 0; i < PURCHASE_MAX_BILLING_COUNT + 2; i++) {
            billingService.deductCpa(impressionId, createConversion(impressionId));
        }

        // then
        // CPA 과금은 최대 횟수까지만 저장된다
        assertEquals(PURCHASE_MAX_BILLING_COUNT, countCpaBillings(impressionId));

        // 첫 전환은 나머지만, 이후 전환은 전환 단가 전액을 차감한다
        verifyDeducted(fixture, REMAINING_AMOUNT, 1);
        verifyConversionPriceDeducted(fixture, PURCHASE_MAX_BILLING_COUNT - 1);

        assertEquals(ReservationStatus.CONFIRMED, reservationStatus(impressionId));
    }

    @Test
    void 전환_과금은_노출과_광고_선정_정보를_조회하지_않고_예약의_스냅샷_값을_사용한다() {

        // given
        TestFixture fixture = createFixture(1, "SIGN_UP");
        UUID impressionId = fixture.impressions().getFirst().impressionId();

        billingService.deductCpm(impressionId);
        updateReservationStatus(impressionId, ReservationStatus.REFUNDED);
        clearInvocations(adImpressionQueryPort, adSelectionQueryPort, advertisementQueryPort);

        UUID conversionId = createConversion(impressionId);

        // when
        // REFUNDED 경로: 광고 ID로 예산을 다시 차감해야 하는 분기
        billingService.deductCpa(impressionId, conversionId);

        // then
        // 다른 모듈의 노출/광고 선정 정보를 조회하지 않는다
        verify(adImpressionQueryPort, never()).getAdSelectionIdByImpressionId(any());
        verify(adSelectionQueryPort, never()).getAdSelection(any());

        // 예약에 저장된 광고 ID로 예산을 차감하고 과금한다
        verifyConversionPriceDeducted(fixture, 1);
        assertCpaBilling(impressionId, conversionId);
    }

    @Test
    void CPA_예약이_없으면_예외가_발생하고_과금하지_않는다() {

        // given
        TestFixture fixture = createFixture(1, "SIGN_UP");
        UUID impressionId = fixture.impressions().getFirst().impressionId();

        // 노출 과금(deductCpm)을 하지 않아 예약이 없는 상태

        // when & then
        assertThrows(
                CpaReservationNotFoundException.class,
                () -> billingService.deductCpa(impressionId, createConversion(impressionId))
        );

        assertEquals(0L, billingRepository.count());
        verify(advertisementQueryPort, never()).deduct(any(), any());
    }

    // ===== helper =====

    private void assertOnlyFirstConversionBilled(String advertisementType) {

        // given
        TestFixture fixture = createFixture(1, advertisementType);
        UUID impressionId = fixture.impressions().getFirst().impressionId();

        billingService.deductCpm(impressionId);
        billingService.deductCpa(impressionId, createConversion(impressionId));
        clearInvocations(advertisementQueryPort);

        // when
        billingService.deductCpa(impressionId, createConversion(impressionId));

        // then
        verify(advertisementQueryPort, never()).deduct(any(), any());
        assertEquals(1L, countCpaBillings(impressionId));
        assertEquals(ReservationStatus.CONFIRMED, reservationStatus(impressionId));
    }

    private void assertCpaBilling(UUID impressionId, UUID conversionId) {
        Billing cpaBilling = billingRepository.findAll().stream()
                .filter(billing -> conversionId.equals(billing.getConversionId()))
                .findFirst()
                .orElseThrow();

        assertEquals(BillingType.CPA, cpaBilling.getBillingType());
        assertEquals(impressionId, cpaBilling.getImpressionId());
        // CPA 과금의 광고 ID는 예약에 저장된 스냅샷 값을 사용한다
        assertEquals(reservation(impressionId).getAdvertisementId(), cpaBilling.getAdvertisementId());
        assertEquals(0, cpaBilling.getBillingAmount().compareTo(CONVERSION_PRICE));
    }

    private void verifyConversionPriceDeducted(TestFixture fixture, int times) {
        verifyDeducted(fixture, CONVERSION_PRICE, times);
    }

    private void verifyDeducted(TestFixture fixture, BigDecimal expectedAmount, int times) {
        verify(advertisementQueryPort, times(times)).deduct(
                eq(fixture.advertisementId()),
                argThat(amount -> amount.compareTo(expectedAmount) == 0)
        );
    }

    private long countCpaBillings(UUID impressionId) {
        return billingRepository.countByImpressionIdAndBillingType(impressionId, BillingType.CPA);
    }

    private ReservationStatus reservationStatus(UUID impressionId) {
        return reservation(impressionId).getStatus();
    }

    private CpaReservation reservation(UUID impressionId) {
        List<CpaReservation> reservations = cpaReservationRepository.findAll().stream()
                .filter(reservation -> impressionId.equals(reservation.getImpressionId()))
                .toList();

        assertEquals(1, reservations.size());

        return reservations.getFirst();
    }

    private void updateReservationStatus(UUID impressionId, ReservationStatus status) {
        jdbcTemplate.update(
                "UPDATE cpa_reservation SET status = ? WHERE impression_id = ?",
                status.name(),
                impressionId
        );
    }
}
