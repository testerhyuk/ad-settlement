package io.github.hyuk.adsettlement.adevent.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
@Table(name = "ad_conversion")
public class AdConversion {
    @Id
    @Column(name = "conversion_id")
    private UUID conversionId;
    @Column(name = "click_id", nullable = false)
    private UUID clickId;
    @Column(name = "advertiser_id", nullable = false)
    private Long advertiserId;
    @Column(name = "external_conversion_id", nullable = false, length = 100)
    private String externalConversionId;
    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;
    @Column(name = "received_at", nullable = false)
    private Instant receivedAt;

    public static AdConversion create(
            UUID clickId, Long advertiserId,
            String externalConversionId, Instant occurredAt
    ) {
        AdConversion adConversion = new AdConversion();

        adConversion.conversionId = UUID.randomUUID();
        adConversion.clickId = clickId;
        adConversion.advertiserId = advertiserId;
        adConversion.externalConversionId = externalConversionId;
        adConversion.occurredAt = occurredAt;
        adConversion.receivedAt = Instant.now();

        return adConversion;
    }
}
