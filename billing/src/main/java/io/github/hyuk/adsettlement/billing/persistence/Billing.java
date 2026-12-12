package io.github.hyuk.adsettlement.billing.persistence;

import io.github.hyuk.adsettlement.billing.persistence.enums.BillingType;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "billing")
@Getter
public class Billing {
    @Id
    @Column(name = "billing_id")
    private UUID billingId;
    @Column(name = "advertiser_id", nullable = false)
    private Long advertiserId;
    @Column(name = "advertisement_id", nullable = false)
    private Long advertisementId;
    @Column(name = "impression_id", nullable = false)
    private UUID impressionId;
    @Column(name = "conversion_id")
    private UUID conversionId;
    @Column(name = "billing_type", nullable = false, length = 10)
    @Enumerated(EnumType.STRING)
    private BillingType billingType;
    @Column(name = "billing_amount", nullable = false, precision = 19, scale = 3)
    private BigDecimal billingAmount;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    public static Billing create(
            Long advertiserId, Long advertisementId, UUID impressionId, UUID conversionId,
            BillingType billingType, BigDecimal billingAmount
    ) {
        Billing billing = new Billing();

        billing.billingId = UUID.randomUUID();
        billing.advertiserId = advertiserId;
        billing.advertisementId = advertisementId;
        billing.impressionId = impressionId;
        billing.conversionId = conversionId;
        billing.billingType = billingType;
        billing.billingAmount = billingAmount;
        billing.createdAt = Instant.now();

        return billing;
    }
}
