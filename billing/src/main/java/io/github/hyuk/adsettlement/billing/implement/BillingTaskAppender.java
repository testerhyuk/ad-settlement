package io.github.hyuk.adsettlement.billing.implement;

import io.github.hyuk.adsettlement.billing.persistence.BillingTask;
import io.github.hyuk.adsettlement.billing.persistence.BillingTaskRepository;
import io.github.hyuk.adsettlement.billing.persistence.enums.BillingType;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
@RequiredArgsConstructor
public class BillingTaskAppender {
    private final BillingTaskRepository billingTaskRepository;

    public void registerCpm(UUID impressionId) {
        BillingTask billingTask = BillingTask.create(
                BillingType.CPM,
                impressionId,
                null
        );

        billingTaskRepository.save(billingTask);
    }

    public void registerCpa(UUID impressionId, UUID conversionId) {
        BillingTask billingTask = BillingTask.create(
                BillingType.CPA,
                impressionId,
                conversionId
        );

        billingTaskRepository.save(billingTask);
    }
}