package io.github.hyuk.adsettlement.bidding.business.model;

import java.math.BigDecimal;
import java.util.UUID;

public record AdSelectionQueryResult(
        UUID adSelectionId,
        Long advertisementId,
        String advertisementType,
        BigDecimal impressionPrice,
        BigDecimal conversionPrice,
        BigDecimal expectedConversionsPerThousandImpressions
) {
}
