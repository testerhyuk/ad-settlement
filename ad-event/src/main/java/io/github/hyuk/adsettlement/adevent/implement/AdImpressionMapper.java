package io.github.hyuk.adsettlement.adevent.implement;

import io.github.hyuk.adsettlement.adevent.business.model.AdImpressionInfo;
import io.github.hyuk.adsettlement.adevent.persistence.AdImpression;

final class AdImpressionMapper {
    private AdImpressionMapper() {
    }

    static AdImpressionInfo toInfo(AdImpression adImpression) {
        return new AdImpressionInfo(
                adImpression.getImpressionId(),
                adImpression.getAdSelectionId(),
                adImpression.getReceivedAt()
        );
    }
}
