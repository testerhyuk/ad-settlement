package io.github.hyuk.adsettlement.publisher.persistence;

import io.github.hyuk.adsettlement.publisher.persistence.enums.AdPlacementFormat;
import io.github.hyuk.adsettlement.publisher.persistence.enums.AdPlacementImageSize;
import io.github.hyuk.adsettlement.publisher.persistence.enums.AdPlacementStatus;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Entity
@Table(name = "ad_placement")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AdPlacement {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "placement_id")
    private Long placementId;
    @Column(name = "publisher_id", nullable = false)
    private Long publisherId;
    @Column(name = "placement_name", length = 100, nullable = false)
    private String placementName;
    @Column(name = "status", length = 10, nullable = false)
    @Enumerated(EnumType.STRING)
    private AdPlacementStatus status;
    @Enumerated(EnumType.STRING)
    @Column(name = "format", nullable = false, length = 20)
    private AdPlacementFormat format;
    @Enumerated(EnumType.STRING)
    @Column(name = "size", nullable = false, length = 30)
    private AdPlacementImageSize size;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;
    @Column(name = "updated_at")
    private Instant updatedAt;

    public static AdPlacement create(
            Long publisherId,
            String placementName,
            AdPlacementImageSize size
    ) {
        AdPlacement adPlacement = new AdPlacement();

        adPlacement.publisherId = publisherId;
        adPlacement.placementName = placementName;
        adPlacement.status = AdPlacementStatus.ACTIVE;
        adPlacement.format = AdPlacementFormat.BANNER;
        adPlacement.size = size;
        adPlacement.createdAt = Instant.now();

        return adPlacement;
    }

    public boolean isActive() {
        return status == AdPlacementStatus.ACTIVE;
    }

    @PreUpdate
    void onUpdate() {
        this.updatedAt = Instant.now();
    }

    public void updateStatus(AdPlacementStatus status) {
        this.status = status;
    }
}
