package io.github.hyuk.adsettlement.billing.persistence;

import io.github.hyuk.adsettlement.billing.persistence.enums.AdvertisementType;
import io.github.hyuk.adsettlement.billing.persistence.enums.ReservationStatus;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "cpa_reservation")
@Getter
public class CpaReservation {
    @Id
    @Column(name = "reservation_id")
    private UUID reservationId;
    @Column(name = "advertiser_id", nullable = false)
    private Long advertiserId;
    @Column(name = "advertisement_id", nullable = false)
    private Long advertisementId;
    @Column(name = "advertisement_type", nullable = false, length = 10)
    @Enumerated(EnumType.STRING)
    private AdvertisementType advertisementType;
    @Column(name = "impression_id", nullable = false, unique = true)
    private UUID impressionId;
    @Column(name = "reservation_amount", nullable = false, precision = 19, scale = 3)
    private BigDecimal reservationAmount;
    @Column(name = "status", nullable = false, length = 20)
    @Enumerated(EnumType.STRING)
    private ReservationStatus status;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;
    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;
    @Column(name = "updated_at")
    private Instant updatedAt;
    @Column(name = "refund_failed_at")
    private Instant refundFailedAt;
    @Column(name = "refund_attempt_count", nullable = false)
    private Integer refundAttemptCount;
    @Column(name = "conversion_price", nullable = false, precision = 19, scale = 3)
    private BigDecimal conversionPrice;

    public static CpaReservation create(
            Long advertiserId,
            Long advertisementId,
            AdvertisementType advertisementType,
            UUID impressionId,
            BigDecimal reservationAmount,
            Instant expiresAt,
            BigDecimal conversionPrice
    ) {
        CpaReservation cpaReservation = new CpaReservation();

        cpaReservation.reservationId = UUID.randomUUID();
        cpaReservation.advertiserId = advertiserId;
        cpaReservation.advertisementId = advertisementId;
        cpaReservation.advertisementType = advertisementType;
        cpaReservation.impressionId = impressionId;
        cpaReservation.reservationAmount = reservationAmount;
        cpaReservation.status = ReservationStatus.RESERVED;
        cpaReservation.createdAt = Instant.now();
        cpaReservation.expiresAt = expiresAt;
        cpaReservation.refundAttemptCount = 0;
        cpaReservation.conversionPrice = conversionPrice;

        return cpaReservation;
    }
}
