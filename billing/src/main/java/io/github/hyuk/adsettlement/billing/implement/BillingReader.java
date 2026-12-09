package io.github.hyuk.adsettlement.billing.implement;

import io.github.hyuk.adsettlement.billing.persistence.BillingRepository;
import io.github.hyuk.adsettlement.billing.persistence.enums.BillingType;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
@RequiredArgsConstructor
public class BillingReader {
    private final BillingRepository billingRepository;

    public Long countByImpressionIdAndBillingType(UUID impressionId, BillingType billingType) {
        return billingRepository.countByImpressionIdAndBillingType(impressionId, billingType);
    }
}
