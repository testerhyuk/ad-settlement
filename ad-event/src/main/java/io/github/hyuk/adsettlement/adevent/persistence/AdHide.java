package io.github.hyuk.adsettlement.adevent.persistence;

import io.github.hyuk.adsettlement.adevent.persistence.enums.HideReason;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
@Table(name = "ad_hide")
public class AdHide {
    @Id
    @Column(name = "hide_id")
    private UUID hideId;
    @Column(name = "impression_id", unique = true, nullable = false)
    private UUID impressionId;
    @Column(name = "visitor_id", nullable = false)
    private UUID visitorId;
    @Column(name = "advertiser_id", nullable = false)
    private Long advertiserId;
    @Column(name = "advertisement_id", nullable = false)
    private Long advertisementId;
    @Column(name = "reason", nullable = false, length = 20)
    @Enumerated(EnumType.STRING)
    private HideReason reason;
    @Column(name = "received_at", nullable = false)
    private Instant receivedAt;

    public static AdHide create(
            UUID impressionId,
            UUID visitorId,
            Long advertiserId,
            Long advertisementId,
            HideReason reason
    ) {
        AdHide adHide = new AdHide();

        adHide.hideId = UUID.randomUUID();
        adHide.impressionId = impressionId;
        adHide.visitorId = visitorId;
        adHide.advertiserId = advertiserId;
        adHide.advertisementId = advertisementId;
        adHide.reason = reason;
        adHide.receivedAt = Instant.now();

        return adHide;
    }
}
