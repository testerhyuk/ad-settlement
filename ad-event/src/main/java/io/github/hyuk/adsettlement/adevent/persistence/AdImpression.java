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
@Table(name = "ad_impression")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
public class AdImpression {
    @Id
    @Column(name = "impression_id")
    private UUID impressionId;
    @Column(name = "ad_selection_id", unique = true, nullable = false)
    private UUID adSelectionId;
    @Column(name = "received_at", nullable = false)
    private Instant receivedAt;

    public static AdImpression create(UUID adSelectionId) {
        AdImpression adImpression = new AdImpression();

        adImpression.impressionId = UUID.randomUUID();
        adImpression.adSelectionId = adSelectionId;
        adImpression.receivedAt = Instant.now();

        return  adImpression;
    }
}
