package io.github.hyuk.adsettlement.adevent.implement;

import io.github.hyuk.adsettlement.adevent.persistence.AdImpression;
import io.github.hyuk.adsettlement.adevent.persistence.AdImpressionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AdImpressionAppender {
    private final AdImpressionRepository adImpressionRepository;

    public boolean appendIfAbsent(AdImpression adImpression) {
        return adImpressionRepository.insertIfAbsent(
                adImpression.getImpressionId(),
                adImpression.getAdSelectionId(),
                adImpression.getReceivedAt()
            ) == 1;
    }
}