package io.github.hyuk.adsettlement.billing.implement;

import io.github.hyuk.adsettlement.billing.exception.BillingTaskRecordFailedException;
import io.github.hyuk.adsettlement.billing.persistence.BillingTaskRepository;
import io.github.hyuk.adsettlement.billing.persistence.enums.BillingTaskStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class BillingTaskUpdater {
    private final BillingTaskRepository billingTaskRepository;

    private static final int MAX_ERROR_LENGTH = 1000;

    public boolean completeCpm(UUID impressionId) {
       return billingTaskRepository.completeCpm(impressionId) > 0;
    }

    public boolean completeCpa(UUID conversionId) {
        return billingTaskRepository.completeCpa(conversionId) > 0;
    }

    public void recordFailure(
            UUID taskId,
            Long advertisementId,
            String errorMessage,
            boolean exhausted
    ) {
        BillingTaskStatus status = exhausted ? BillingTaskStatus.FAILED : BillingTaskStatus.PENDING;

        String lastError = truncate(errorMessage);

        int updated = billingTaskRepository.recordFailure(
                advertisementId,
                lastError,
                status.name(),
                Instant.now(),
                taskId
        );

        if (updated != 1) {
            throw new BillingTaskRecordFailedException(
                    "과금 내역 저장에 실패했습니다."
                    + " taskId: " + taskId
                    + ", advertisementId: " + advertisementId
            );
        }
    }

    private String truncate(String errorMessage) {
        if (errorMessage == null) {
            return null;
        }
        return errorMessage.length() <= MAX_ERROR_LENGTH
                ? errorMessage
                : errorMessage.substring(0, MAX_ERROR_LENGTH);
    }
}