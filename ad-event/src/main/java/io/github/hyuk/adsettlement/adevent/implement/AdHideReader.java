package io.github.hyuk.adsettlement.adevent.implement;

import io.github.hyuk.adsettlement.adevent.persistence.AdHideRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class AdHideReader {
    private final AdHideRepository adHideRepository;

    public List<Long> findHiddenAdvertiserIds(UUID visitorId, Instant since) {
        return adHideRepository.findHiddenAdvertiserIds(visitorId, since);
    }
}
