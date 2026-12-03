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
@Table(name = "ad_click")
public class AdClick {
    @Id
    @Column(name = "click_id")
    private UUID clickId;
    @Column(name = "impression_id", nullable = false)
    private UUID impressionId;
    @Column(name = "received_at", nullable = false)
    private Instant receivedAt;
    @Column(name = "idempotency_key", nullable = false, unique = true)
    private UUID idempotencyKey;

    public static AdClick create(UUID impressionId, UUID idempotencyKey) {
        AdClick adClick = new AdClick();

        adClick.clickId = UUID.randomUUID();
        adClick.impressionId = impressionId;
        adClick.receivedAt = Instant.now();
        adClick.idempotencyKey = idempotencyKey;

        return adClick;
    }
}
