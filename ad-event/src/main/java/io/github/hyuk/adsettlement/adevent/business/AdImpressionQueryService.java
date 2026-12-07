package io.github.hyuk.adsettlement.adevent.business;

import io.github.hyuk.adsettlement.adevent.implement.AdImpressionReader;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdImpressionQueryService {
    private final AdImpressionReader adImpressionReader;

    public UUID getAdSelectionIdByImpressionId(UUID impressionId) {
        return adImpressionReader.getAdSelectionIdByImpressionId(impressionId);
    }
}
