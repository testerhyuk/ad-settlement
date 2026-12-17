package io.github.hyuk.adsettlement.adevent.implement;

import io.github.hyuk.adsettlement.adevent.business.model.AdClickInfo;
import io.github.hyuk.adsettlement.adevent.persistence.AdClick;
import io.github.hyuk.adsettlement.adevent.persistence.AdClickRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class AdClickAppender {
    private final AdClickRepository adClickRepository;

    public Optional<AdClickInfo> appendIfAbsent(UUID impressionId, UUID idempotencyKey) {
        AdClick adClick = AdClick.create(impressionId, idempotencyKey);

        int insertedCount = adClickRepository.insertIfAbsent(
                adClick.getClickId(),
                adClick.getImpressionId(),
                adClick.getReceivedAt(),
                adClick.getIdempotencyKey()
        );

        if (insertedCount == 0) return Optional.empty();

        return Optional.of(AdClickMapper.toInfo(adClick));
    }
}
