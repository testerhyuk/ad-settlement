package io.github.hyuk.adsettlement.bidding.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
@Table(name = "ad_selection")
public class AdSelection {
    @Id
    @Column(name = "ad_selection_id")
    private UUID adSelectionId;
    @Column(name = "advertisement_id", nullable = false)
    private Long advertisementId;
    @Column(name = "publisher_id", nullable = false)
    private Long publisherId;
    @Column(name = "placement_id", nullable = false)
    private Long placementId;
    @Column(name = "advertisement_type", nullable = false, length = 10)
    private String advertisementType;
    @Column(name = "impression_price", nullable = false, precision = 19)
    private BigDecimal impressionPrice;
    @Column(name = "conversion_price", nullable = false, precision = 19)
    private BigDecimal conversionPrice;
    @Column(name = "expected_conversions_per_thousand_impressions", nullable = false, precision = 19, scale = 8)
    private BigDecimal expectedConversionsPerThousandImpressions;
    @Column(name = "expected_ecpm", nullable = false, precision = 19, scale = 8)
    private BigDecimal expectedEcpm;
    @Column(name = "selected_at", nullable = false)
    private Instant selectedAt;
    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;
    @Column(name = "landing_url", nullable = false, columnDefinition = "TEXT")
    private String landingUrl;
    @Column(name = "visitor_id")
    private UUID visitorId;
    @Column(name = "creative_id")
    private Long creativeId;

    public static AdSelection create(
            Long advertisementId, Long publisherId, Long placementId, String advertisementType,
            BigDecimal impressionPrice, BigDecimal conversionPrice, BigDecimal expectedConversionsPerThousandImpressions,
            BigDecimal expectedEcpm, Instant selectedAt, Instant expiresAt, String landingUrl, UUID visitorId,
            Long creativeId
    ) {
       AdSelection adSelection = new AdSelection();

       adSelection.adSelectionId = UUID.randomUUID();
       adSelection.advertisementId = advertisementId;
       adSelection.publisherId = publisherId;
       adSelection.placementId = placementId;
       adSelection.advertisementType = advertisementType;
       adSelection.impressionPrice = impressionPrice;
       adSelection.conversionPrice = conversionPrice;
       adSelection.expectedConversionsPerThousandImpressions = expectedConversionsPerThousandImpressions;
       adSelection.expectedEcpm = expectedEcpm;
       adSelection.selectedAt = selectedAt;
       adSelection.expiresAt = expiresAt;
       adSelection.landingUrl = landingUrl;
       adSelection.visitorId = visitorId;
       adSelection.creativeId = creativeId;

       return adSelection;
    }
}
