package io.github.hyuk.adsettlement.billing.business.model;

import java.math.BigDecimal;
import java.util.UUID;

public record AdSelectionInfo(
        UUID adSelectionId,
        Long advertisementId,
        String advertisementType,
        BigDecimal impressionPrice,
        BigDecimal conversionPrice,
        BigDecimal expectedConversionsPerThousandImpressions
) {
}
