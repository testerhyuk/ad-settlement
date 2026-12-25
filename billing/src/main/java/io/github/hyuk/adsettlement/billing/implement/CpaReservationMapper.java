package io.github.hyuk.adsettlement.billing.implement;

import io.github.hyuk.adsettlement.billing.business.model.CpaReservationInfo;
import io.github.hyuk.adsettlement.billing.business.model.ExpiredReservationInfo;
import io.github.hyuk.adsettlement.billing.persistence.CpaReservation;
import io.github.hyuk.adsettlement.billing.persistence.enums.AdvertisementType;
import io.github.hyuk.adsettlement.billing.persistence.enums.ReservationStatus;
import io.github.hyuk.adsettlement.billing.persistence.projection.ExpiredReservation;

final class CpaReservationMapper {
    private CpaReservationMapper() {}

    static CpaReservationInfo toInfo(CpaReservation cpaReservation) {
        return new CpaReservationInfo(
                cpaReservation.getReservationId(),
                cpaReservation.getAdvertiserId(),
                cpaReservation.getAdvertisementId(),
                cpaReservation.getImpressionId(),
                cpaReservation.getReservationAmount(),
                cpaReservation.getStatus().equals(ReservationStatus.RESERVED),
                cpaReservation.getStatus().equals(ReservationStatus.REFUNDED),
                cpaReservation.getStatus().equals(ReservationStatus.CONFIRMED),
                cpaReservation.getAdvertisementType().equals(AdvertisementType.PURCHASE),
                cpaReservation.getCreatedAt(),
                cpaReservation.getExpiresAt(),
                cpaReservation.getUpdatedAt(),
                cpaReservation.getConversionPrice()
        );
    }

    static ExpiredReservationInfo toInfo(ExpiredReservation expiredReservation) {
        return new ExpiredReservationInfo(
                expiredReservation.reservationId(),
                expiredReservation.advertisementId(),
                expiredReservation.reservationAmount()
        );
    }
}
