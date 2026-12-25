package io.github.hyuk.adsettlement.adevent.business;

import io.github.hyuk.adsettlement.adevent.business.properties.AdHideProperties;
import io.github.hyuk.adsettlement.adevent.implement.AdHideReader;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AdHideQueryService {
    private final AdHideReader adHideReader;
    private final AdHideProperties adHideProperties;

    @Transactional(readOnly = true)
    public List<Long> getHiddenAdvertiserIds(UUID visitorId) {
        Instant since = Instant.now().minus(adHideProperties.duration());

        return adHideReader.findHiddenAdvertiserIds(visitorId, since);
    }
}
