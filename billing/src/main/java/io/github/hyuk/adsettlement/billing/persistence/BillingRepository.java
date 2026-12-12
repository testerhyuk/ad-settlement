package io.github.hyuk.adsettlement.billing.persistence;

import io.github.hyuk.adsettlement.billing.persistence.enums.BillingType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface BillingRepository extends JpaRepository<Billing, UUID> {
    // 노출 1건에 대해 저장된 특정 유형의 과금 건수 (PURCHASE 전환 과금 횟수 제한 확인용)
    long countByImpressionIdAndBillingType(UUID impressionId, BillingType billingType);
}
