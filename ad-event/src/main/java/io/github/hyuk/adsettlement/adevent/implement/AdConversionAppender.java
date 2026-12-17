package io.github.hyuk.adsettlement.adevent.implement;

import io.github.hyuk.adsettlement.adevent.business.model.AdConversionInfo;
import io.github.hyuk.adsettlement.adevent.persistence.AdConversion;
import io.github.hyuk.adsettlement.adevent.persistence.AdConversionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class AdConversionAppender {
    private final AdConversionRepository adConversionRepository;

    public Optional<AdConversionInfo> appendIfAbsent(
            UUID clickId,
            Long advertiserId,
            String externalConversionId,
            Instant occurredAt
    ) {
        AdConversion adConversion = AdConversion.create(
                clickId,
                advertiserId,
                externalConversionId,
                occurredAt
        );

        int insertedCount = adConversionRepository.insertIfAbsent(
                adConversion.getConversionId(),
                adConversion.getClickId(),
                adConversion.getAdvertiserId(),
                adConversion.getExternalConversionId(),
                adConversion.getOccurredAt(),
                adConversion.getReceivedAt()
        );

        if (insertedCount == 0) return Optional.empty();

        return Optional.of(AdConversionMapper.toInfo(adConversion));
    }
}
