package io.github.hyuk.adsettlement.adevent.implement;

import io.github.hyuk.adsettlement.adevent.persistence.AdImpressionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
@RequiredArgsConstructor
public class AdImpressionReader {
    private final AdImpressionRepository adImpressionRepository;

    public UUID findExistingImpressionId(UUID adSelectionId) {
        return adImpressionRepository.findByAdSelectionId(adSelectionId)
                .orElseThrow()
                .getImpressionId();
    }
}
