package io.github.hyuk.adsettlement.bidding.business.port;

import java.util.List;
import java.util.UUID;

public interface HiddenAdvertiserQueryPort {
    List<Long> getHiddenAdvertiserIds(UUID visitorId);
}
