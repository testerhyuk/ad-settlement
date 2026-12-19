package io.github.hyuk.adsettlement.billing.business;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class BillingExecutor {
    private final BillingService billingService;
    private final BillingTaskService billingTaskService;

    public void executeCpm(UUID impressionId) {
        try {
            billingService.deductCpm(impressionId);
        } catch (Exception e) {
            try {
                billingTaskService.recordFailure(
                        impressionId,
                        null,
                        e.getMessage()
                );
            } catch (Exception recordEx) {
                log.error(
                        "과금 task 실패 기록 실패. impressionId={}",
                        impressionId,
                        recordEx
                );
            }
        }
    }

    public void executeCpa(UUID impressionId, UUID conversionId) {
        try {
            billingService.deductCpa(impressionId, conversionId);
        } catch (Exception e) {
            try {
                billingTaskService.recordFailure(
                        impressionId,
                        conversionId,
                        e.getMessage()
                );
            } catch (Exception recordEx) {
                log.error(
                        "과금 task 실패 기록 실패. impressionId={}, conversionId={}",
                        impressionId,
                        conversionId,
                        recordEx
                );
            }
        }
    }
}
