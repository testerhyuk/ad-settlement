package io.github.hyuk.adsettlement.billing.persistence;

import io.github.hyuk.adsettlement.billing.persistence.enums.BillingType;
import io.github.hyuk.adsettlement.billing.persistence.projection.AdvertisementSpendSum;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface BillingRepository extends JpaRepository<Billing, UUID> {
    // 노출 1건에 대해 저장된 특정 유형의 과금 건수 (PURCHASE 전환 과금 횟수 제한 확인용)
    long countByImpressionIdAndBillingType(UUID impressionId, BillingType billingType);

    @Query("""
    SELECT b.advertisementId AS advertisementId,
        SUM(CASE WHEN b.createdAt >= :todayStart THEN b.billingAmount ELSE 0 END) AS today,
        SUM(b.billingAmount) AS thisMonth
    FROM Billing b
    WHERE b.advertisementId IN :advertisementIds
        AND b.createdAt >= :monthStart
    GROUP BY b.advertisementId
    """)
    List<AdvertisementSpendSum> sumSpends(
            @Param("advertisementIds") List<Long> advertisementIds,
            @Param("todayStart") Instant todayStart,
            @Param("monthStart") Instant monthStart
    );
}
