package io.github.hyuk.adsettlement.billing.implement;

import io.github.hyuk.adsettlement.billing.business.model.BillingTaskInfo;
import io.github.hyuk.adsettlement.billing.persistence.BillingTask;
import io.github.hyuk.adsettlement.billing.persistence.BillingTaskRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class BillingTaskReader {
    private final BillingTaskRepository billingTaskRepository;

    public Optional<BillingTaskInfo> readPendingForUpdate(UUID impressionId, UUID conversionId) {
        Optional<BillingTask> billingTask = (conversionId == null)
                ? billingTaskRepository.findPendingCpmForUpdate(impressionId)
                : billingTaskRepository.findPendingCpaForUpdate(conversionId);

        return billingTask.map(BillingTaskMapper::toInfo);
    }

    public List<BillingTaskInfo> findRetryTargets(Instant threshold, Integer fetchSize) {
        return billingTaskRepository.findRetryTargets(threshold, fetchSize)
                .stream()
                .map(BillingTaskMapper::toInfo)
                .toList();
    }
}
