package io.github.hyuk.adsettlement.billing.persistence;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface BillingTaskRepository extends JpaRepository<BillingTask, UUID> {
    @Modifying
    @Query("""
    UPDATE BillingTask b
    SET b.status =
        io.github.hyuk.adsettlement.billing.persistence.enums.BillingTaskStatus.COMPLETED
    WHERE b.impressionId = :impressionId
        AND b.status =
            io.github.hyuk.adsettlement.billing.persistence.enums.BillingTaskStatus.PENDING
        AND b.billingType =
            io.github.hyuk.adsettlement.billing.persistence.enums.BillingType.CPM
    """)
    int completeCpm(
            @Param("impressionId") UUID impressionId
    );

    @Modifying
    @Query("""
    UPDATE BillingTask b
    SET b.status =
        io.github.hyuk.adsettlement.billing.persistence.enums.BillingTaskStatus.COMPLETED
    WHERE b.conversionId = :conversionId
        AND b.status =
            io.github.hyuk.adsettlement.billing.persistence.enums.BillingTaskStatus.PENDING
        AND b.billingType =
            io.github.hyuk.adsettlement.billing.persistence.enums.BillingType.CPA
    """)
    int completeCpa(
            @Param("conversionId") UUID conversionId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
    SELECT b
    FROM BillingTask b
    WHERE b.impressionId = :impressionId
        AND b.status =
            io.github.hyuk.adsettlement.billing.persistence.enums.BillingTaskStatus.PENDING
        AND b.billingType =
            io.github.hyuk.adsettlement.billing.persistence.enums.BillingType.CPM
    """)
    Optional<BillingTask> findPendingCpmForUpdate(
            @Param("impressionId") UUID impressionId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
    SELECT b
    FROM BillingTask b
    WHERE b.conversionId = :conversionId
        AND b.status =
            io.github.hyuk.adsettlement.billing.persistence.enums.BillingTaskStatus.PENDING
        AND b.billingType =
            io.github.hyuk.adsettlement.billing.persistence.enums.BillingType.CPA
    """)
    Optional<BillingTask> findPendingCpaForUpdate(
            @Param("conversionId") UUID conversionId
    );

    @Modifying
    @Query(value = """
    UPDATE billing_task
    SET attempt_count = attempt_count + 1,
        advertisement_id = :advertisementId,
        last_error = :lastError,
        status = :status,
        updated_at = :updatedAt
    WHERE task_id = :taskId
    """, nativeQuery = true)
    int recordFailure(
            @Param("advertisementId") Long advertisementId,
            @Param("lastError") String lastError,
            @Param("status") String status,
            @Param("updatedAt") Instant updatedAt,
            @Param("taskId") UUID taskId
    );

    @Query("""
    SELECT b
    FROM BillingTask b
    WHERE b.status =
        io.github.hyuk.adsettlement.billing.persistence.enums.BillingTaskStatus.PENDING
            AND b.createdAt < :threshold
    ORDER BY b.createdAt ASC
    LIMIT :fetchSize
    """)
    List<BillingTask> findRetryTargets(
            @Param("threshold") Instant threshold,
            @Param("fetchSize") Integer fetchSize
    );
}
