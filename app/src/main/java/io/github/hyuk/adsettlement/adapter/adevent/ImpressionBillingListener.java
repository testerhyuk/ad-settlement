package io.github.hyuk.adsettlement.adapter.adevent;

import io.github.hyuk.adsettlement.adevent.business.event.ImpressionCollectedEvent;
import io.github.hyuk.adsettlement.billing.business.BillingExecutor;
import io.github.hyuk.adsettlement.billing.business.BillingTaskService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
public class ImpressionBillingListener {
    private final BillingExecutor billingExecutor;
    private final BillingTaskService billingTaskService;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public void handleImpressionBilling(ImpressionCollectedEvent event) {
        billingExecutor.executeCpm(event.impressionId());
    }

    @TransactionalEventListener(phase = TransactionPhase.BEFORE_COMMIT)
    public void handleImpressionBillingTask(ImpressionCollectedEvent event) {
        billingTaskService.registerCpm(event.impressionId());
    }
}
