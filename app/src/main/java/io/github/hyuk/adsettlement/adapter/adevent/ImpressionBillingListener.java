package io.github.hyuk.adsettlement.adapter.adevent;

import io.github.hyuk.adsettlement.adevent.business.event.ImpressionCollectedEvent;
import io.github.hyuk.adsettlement.billing.business.BillingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
@Slf4j
public class ImpressionBillingListener {
    private final BillingService billingService;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void handleImpressionBilling(ImpressionCollectedEvent event) {
        try {
            billingService.deductCpm(event.impressionId());
        } catch (Exception e) {
            log.error("노출 과금 실패 impressionId={}", event.impressionId(), e);
        }

    }
}
