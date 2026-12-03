package io.github.hyuk.adsettlement.adevent.implement;

import io.github.hyuk.adsettlement.adevent.persistence.AdConversion;
import io.github.hyuk.adsettlement.adevent.persistence.AdConversionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AdConversionAppender {
    private final AdConversionRepository adConversionRepository;

    public boolean appendIfAbsent(AdConversion adConversion) {
        return adConversionRepository.insertIfAbsent(
                adConversion.getConversionId(),
                adConversion.getClickId(),
                adConversion.getAdvertiserId(),
                adConversion.getExternalConversionId(),
                adConversion.getOccurredAt(),
                adConversion.getReceivedAt()
        ) == 1;
    }
}
