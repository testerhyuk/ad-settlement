package io.github.hyuk.adsettlement.adevent.implement;

import io.github.hyuk.adsettlement.adevent.exception.AdImpressionNotFoundException;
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
                .orElseThrow(() -> new IllegalStateException(
                        "광고 노출 중복 저장이 감지되었으나 기존 노출 정보를 조회할 수 없습니다. adSelectionId: "
                                + adSelectionId))
                .getImpressionId();
    }

    public UUID getAdSelectionIdByImpressionId(UUID impressionId) {
        return adImpressionRepository.findByImpressionId(impressionId)
                .orElseThrow(() -> new AdImpressionNotFoundException("노출된 적 없는 광고입니다."))
                .getAdSelectionId();
    }
}
