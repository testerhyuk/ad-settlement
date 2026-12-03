package io.github.hyuk.adsettlement.adevent.implement;

import io.github.hyuk.adsettlement.adevent.persistence.AdClick;
import io.github.hyuk.adsettlement.adevent.persistence.AdClickRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AdClickAppender {
    private final AdClickRepository adClickRepository;

    public boolean append(AdClick adClick) {
        return adClickRepository.insertIfAbsent(
                adClick.getClickId(),
                adClick.getImpressionId(),
                adClick.getReceivedAt(),
                adClick.getIdempotencyKey()
        ) == 1;
    }
}
