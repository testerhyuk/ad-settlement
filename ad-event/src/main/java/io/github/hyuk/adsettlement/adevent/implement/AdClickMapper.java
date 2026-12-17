package io.github.hyuk.adsettlement.adevent.implement;

import io.github.hyuk.adsettlement.adevent.business.model.AdClickInfo;
import io.github.hyuk.adsettlement.adevent.persistence.AdClick;

final class AdClickMapper {
    private AdClickMapper() {}

    static AdClickInfo toInfo(AdClick adClick) {
        return new AdClickInfo(
                adClick.getClickId(),
                adClick.getImpressionId(),
                adClick.getReceivedAt()
        );
    }
}
