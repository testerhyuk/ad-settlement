package io.github.hyuk.adsettlement.billing.batch;

import io.github.hyuk.adsettlement.billing.business.BillingExecutor;
import io.github.hyuk.adsettlement.billing.business.BillingTaskService;
import io.github.hyuk.adsettlement.billing.business.model.BillingTaskInfo;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class BillingTaskScheduler {
    private final BillingTaskService billingTaskService;
    private final BillingExecutor billingExecutor;

    @Scheduled(fixedDelayString = "${billing.task.fixed-delay}")
    public void runRetryScheduler() {
        List<BillingTaskInfo> retryTargets = billingTaskService.findRetryTargets();

        for (BillingTaskInfo target : retryTargets) {
            if (target.cpa()) {
                billingExecutor.executeCpa(target.impressionId(), target.conversionId());
            } else {
                billingExecutor.executeCpm(target.impressionId());
            }
        }
    }
}
