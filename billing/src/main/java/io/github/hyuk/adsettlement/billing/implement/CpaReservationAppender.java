package io.github.hyuk.adsettlement.billing.implement;

import io.github.hyuk.adsettlement.billing.exception.AdvertisementTypeMismatchException;
import io.github.hyuk.adsettlement.billing.persistence.CpaReservation;
import io.github.hyuk.adsettlement.billing.persistence.CpaReservationRepository;
import io.github.hyuk.adsettlement.billing.persistence.enums.AdvertisementType;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class CpaReservationAppender {
    private final CpaReservationRepository cpaReservationRepository;

    public void saveCpaReservation(
            Long advertiserId,
            Long advertisementId,
            String advertisementType,
            UUID impressionId,
            BigDecimal reservationAmount,
            Instant expiresAt,
            BigDecimal conversionPrice
    ) {
        AdvertisementType convertedAdvertisementType;

        try {
            convertedAdvertisementType = AdvertisementType.valueOf(advertisementType);
        } catch (IllegalArgumentException exception) {
            throw new AdvertisementTypeMismatchException(
                    "AdvertisementType으로 변환할 수 없는 값입니다."
                    + " advertisementType: " + advertisementType
                    + ", advertiserId: " + advertiserId
                    + ", advertisementId: " + advertisementId
            );
        }

        CpaReservation reservation = CpaReservation.create(
                advertiserId,
                advertisementId,
                convertedAdvertisementType,
                impressionId,
                reservationAmount,
                expiresAt,
                conversionPrice
        );

        cpaReservationRepository.save(reservation);
    }
}
