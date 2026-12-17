package io.github.hyuk.adsettlement.adevent.implement;

import io.github.hyuk.adsettlement.adevent.business.model.AdConversionInfo;
import io.github.hyuk.adsettlement.adevent.persistence.AdConversion;

final class AdConversionMapper {
    private AdConversionMapper() {}

    static AdConversionInfo toInfo(AdConversion adConversion) {
        return new AdConversionInfo(
                adConversion.getConversionId(),
                adConversion.getClickId(),
                adConversion.getAdvertiserId(),
                adConversion.getExternalConversionId(),
                adConversion.getOccurredAt(),
                adConversion.getReceivedAt()
        );
    }
}
