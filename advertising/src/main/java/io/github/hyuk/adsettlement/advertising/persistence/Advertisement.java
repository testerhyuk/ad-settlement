package io.github.hyuk.adsettlement.advertising.persistence;

import io.github.hyuk.adsettlement.advertising.persistence.enums.AdvertisementStatus;
import io.github.hyuk.adsettlement.advertising.persistence.enums.AdvertisementType;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "advertisement")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
public class Advertisement {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "advertisement_id")
    private Long advertisementId;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "advertiser_id", nullable = false)
    private Advertiser advertiser;
    @Column(name = "advertisement_name", nullable = false, length = 100)
    private String advertisementName;
    @Column(name = "budget_amount", precision = 19, scale = 2, nullable = false)
    private BigDecimal budgetAmount;
    @Column(name = "impression_price", precision = 19, scale = 2, nullable = false)
    private BigDecimal impressionPrice;
    @Column(name = "conversion_price", precision = 19, scale = 2, nullable = false)
    private BigDecimal conversionPrice;
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private AdvertisementStatus status;
    @Column(name = "advertisement_type", nullable = false, length = 10)
    @Enumerated(EnumType.STRING)
    private AdvertisementType advertisementType;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;
    @Column(name = "started_at", nullable = false)
    private Instant startedAt;
    @Column(name = "expired_at", nullable = false)
    private Instant expiredAt;
    @Column(name = "landing_url", nullable = false, columnDefinition = "TEXT")
    private String landingUrl;

    public static Advertisement create(
            Advertiser advertiser, String advertisementName, BigDecimal budgetAmount,
            BigDecimal impressionPrice, BigDecimal conversionPrice, AdvertisementStatus status,
            AdvertisementType advertisementType ,Instant startedAt, Instant expiredAt, String landingUrl
    ) {
        Advertisement advertisement = new Advertisement();

        advertisement.advertiser = advertiser;
        advertisement.advertisementName = advertisementName;
        advertisement.budgetAmount = budgetAmount;
        advertisement.impressionPrice = impressionPrice;
        advertisement.conversionPrice = conversionPrice;
        advertisement.status = status;
        advertisement.advertisementType = advertisementType;
        advertisement.createdAt = Instant.now();
        advertisement.startedAt = startedAt;
        advertisement.expiredAt = expiredAt;
        advertisement.landingUrl = landingUrl;

        return advertisement;
    }
}
