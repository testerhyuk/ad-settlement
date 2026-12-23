package io.github.hyuk.adsettlement.adapter.adevent;

import io.github.hyuk.adsettlement.adevent.business.AdHideQueryService;
import io.github.hyuk.adsettlement.bidding.business.port.HiddenAdvertiserQueryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class BiddingHiddenAdvertiserQueryAdapter implements HiddenAdvertiserQueryPort {
    private final AdHideQueryService adHideQueryService;

    @Override
    public List<Long> getHiddenAdvertiserIds(UUID visitorId) {
        return adHideQueryService.getHiddenAdvertiserIds(visitorId);
    }
}
