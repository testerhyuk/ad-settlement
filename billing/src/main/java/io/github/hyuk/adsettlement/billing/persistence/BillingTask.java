package io.github.hyuk.adsettlement.billing.persistence;

import io.github.hyuk.adsettlement.billing.persistence.enums.BillingTaskStatus;
import io.github.hyuk.adsettlement.billing.persistence.enums.BillingType;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "billing_task")
@Getter
public class BillingTask {
    @Id
    @Column(name = "task_id")
    private UUID taskId;
    @Column(name = "billing_type", nullable = false, length = 10)
    @Enumerated(EnumType.STRING)
    private BillingType billingType;
    @Column(name = "impression_id", nullable = false)
    private UUID impressionId;
    @Column(name = "conversion_id")
    private UUID conversionId;
    @Column(name = "advertisement_id")
    private Long advertisementId;
    @Column(name = "status", nullable = false, length = 20)
    @Enumerated(EnumType.STRING)
    private BillingTaskStatus status;
    @Column(name = "attempt_count", nullable = false)
    private Integer attemptCount;
    @Column(name = "last_error", length = 1000)
    private String lastError;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;
    @Column(name = "updated_at")
    private Instant updatedAt;

    public static BillingTask create(
            BillingType billingType,
            UUID impressionId,
            UUID conversionId
    ) {
        BillingTask billingTask = new BillingTask();

        billingTask.taskId = UUID.randomUUID();
        billingTask.billingType = billingType;
        billingTask.impressionId = impressionId;
        billingTask.conversionId = conversionId;
        billingTask.advertisementId = null;
        billingTask.status = BillingTaskStatus.PENDING;
        billingTask.attemptCount = 0;
        billingTask.lastError = null;
        billingTask.createdAt = Instant.now();
        billingTask.updatedAt = null;

        return billingTask;
    }
}
