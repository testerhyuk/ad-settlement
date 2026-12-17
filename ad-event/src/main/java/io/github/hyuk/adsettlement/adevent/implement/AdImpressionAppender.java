package io.github.hyuk.adsettlement.adevent.implement;

import io.github.hyuk.adsettlement.adevent.business.model.AdImpressionInfo;
import io.github.hyuk.adsettlement.adevent.persistence.AdImpression;
import io.github.hyuk.adsettlement.adevent.persistence.AdImpressionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class AdImpressionAppender {
    private final AdImpressionRepository adImpressionRepository;

    public Optional<AdImpressionInfo> appendIfAbsent(UUID adSelectionId) {
        AdImpression adImpression = AdImpression.create(adSelectionId);

        int insertedCount = adImpressionRepository.insertIfAbsent(
                adImpression.getImpressionId(),
                adImpression.getAdSelectionId(),
                adImpression.getReceivedAt()
        );

        if (insertedCount == 0) return Optional.empty();

        return Optional.of(AdImpressionMapper.toInfo(adImpression));
    }
}