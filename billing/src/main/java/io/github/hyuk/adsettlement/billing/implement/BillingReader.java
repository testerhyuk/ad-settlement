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

    public Long countCpa(UUID impressionId) {
        return billingRepository.countByImpressionIdAndBillingType(
                impressionId,
                BillingType.CPA
        );
    }
}
