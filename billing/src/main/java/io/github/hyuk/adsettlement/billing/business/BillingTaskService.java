package io.github.hyuk.adsettlement.billing.business;

import io.github.hyuk.adsettlement.billing.business.model.AdSelectionInfo;
import io.github.hyuk.adsettlement.billing.business.model.BillingTaskInfo;
import io.github.hyuk.adsettlement.billing.business.port.AdImpressionQueryPort;
import io.github.hyuk.adsettlement.billing.business.port.AdSelectionQueryPort;
import io.github.hyuk.adsettlement.billing.business.port.AdvertisementQueryPort;
import io.github.hyuk.adsettlement.billing.business.properties.BillingProperties;
import io.github.hyuk.adsettlement.billing.implement.BillingTaskAppender;
import io.github.hyuk.adsettlement.billing.implement.BillingTaskReader;
import io.github.hyuk.adsettlement.billing.implement.BillingTaskUpdater;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class BillingTaskService {
    private final BillingTaskAppender billingTaskAppender;
    private final BillingTaskReader billingTaskReader;
    private final BillingTaskUpdater billingTaskUpdater;
    private final AdvertisementQueryPort advertisementQueryPort;
    private final AdSelectionQueryPort adSelectionQueryPort;
    private final AdImpressionQueryPort adImpressionQueryPort;
    private final BillingProperties billingProperties;

    @Transactional
    public void registerCpm(UUID impressionId) {
        billingTaskAppender.registerCpm(impressionId);
    }

    @Transactional
    public void registerCpa(UUID impressionId, UUID conversionId) {
        billingTaskAppender.registerCpa(impressionId, conversionId);
    }

    @Transactional
    public void recordFailure(
            UUID impressionId,
            UUID conversionId,
            String errorMessage
    ) {
        Optional<BillingTaskInfo> found = billingTaskReader.readPendingForUpdate(
                impressionId, conversionId
        );

        if (found.isEmpty()) return;

        BillingTaskInfo billingTaskInfo = found.get();

        Long advertisementId = findAdvertisementId(billingTaskInfo.impressionId());

        int maxAttempts = billingProperties.task().maxAttempts();
        int attemptCount = billingTaskInfo.attemptCount() + 1;
        boolean exhausted = attemptCount >= maxAttempts;

        // 과금 실패 기록
        billingTaskUpdater.recordFailure(
                billingTaskInfo.taskId(),
                advertisementId,
                errorMessage,
                exhausted
        );

        // 광고 중지 요청
        if (exhausted) {
            advertisementQueryPort.suspend(advertisementId);

            log.error("과금 task 실패. " +
                    "billingType={}, impressionId={}, conversionId={}, attemptCount={}",
                    billingTaskInfo.cpa() ? "CPA" : "CPM",
                    billingTaskInfo.impressionId(),
                    billingTaskInfo.conversionId(),
                    attemptCount
            );
        } else {
            log.warn("과금 task 실패. " +
                            "billingType={}, impressionId={}, conversionId={}, attemptCount={}",
                    billingTaskInfo.cpa() ? "CPA" : "CPM",
                    billingTaskInfo.impressionId(),
                    billingTaskInfo.conversionId(),
                    attemptCount
            );
        }
    }

    @Transactional(readOnly = true)
    public List<BillingTaskInfo> findRetryTargets() {
        Duration retryAfter = billingProperties.task().retryAfter();
        Integer fetchSize = billingProperties.task().fetchSize();

        Instant threshold = Instant.now().minus(retryAfter);

        return billingTaskReader.findRetryTargets(threshold, fetchSize);
    }

    private Long findAdvertisementId(UUID impressionId) {
        // 광고 선정 ID 조회
        UUID adSelectionId = adImpressionQueryPort.getAdSelectionIdByImpressionId(impressionId);

        // 광고 선정 정보 조회
        AdSelectionInfo adSelectionInfo = adSelectionQueryPort.getAdSelection(adSelectionId);

        return adSelectionInfo.advertisementId();
    }
}
