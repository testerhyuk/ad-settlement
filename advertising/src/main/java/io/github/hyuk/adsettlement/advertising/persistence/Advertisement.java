package io.github.hyuk.adsettlement.advertising.persistence;

import io.github.hyuk.adsettlement.advertising.persistence.enums.AdvertisementCategory;
import io.github.hyuk.adsettlement.advertising.persistence.enums.AdvertisementStatus;
import io.github.hyuk.adsettlement.advertising.persistence.enums.AdvertisementTopic;
import io.github.hyuk.adsettlement.advertising.persistence.enums.AdvertisementType;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.SortedSet;
import java.util.TreeSet;

@Entity
@Table(name = "advertisement")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
public class Advertisement {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "advertisement_id")
    private Long advertisementId;
    @Column(name = "advertiser_id", nullable = false)
    private Long advertiserId;
    @Column(name = "advertisement_name", nullable = false, length = 100)
    private String advertisementName;
    @Column(name = "budget_amount", precision = 19, scale = 2, nullable = false)
    private BigDecimal budgetAmount;
    @Column(name = "average_daily_budget", precision = 19, nullable = false)
    private BigDecimal averageDailyBudget;
    @Column(name = "impression_price", precision = 19, nullable = false)
    private BigDecimal impressionPrice;
    @Column(name = "conversion_price", precision = 19, nullable = false)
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
    @Column(name = "topics", nullable = false)
    @JdbcTypeCode(SqlTypes.ARRAY)
    @Enumerated(EnumType.STRING)
    private SortedSet<AdvertisementTopic> topics = new TreeSet<>();
    @Column(name = "categories", nullable = false)
    @JdbcTypeCode(SqlTypes.ARRAY)
    @Enumerated(EnumType.STRING)
    private SortedSet<AdvertisementCategory> categories = new TreeSet<>();

    public static Advertisement create(
            Long advertiserId, String advertisementName, BigDecimal budgetAmount,
            BigDecimal averageDailyBudget, BigDecimal impressionPrice, BigDecimal conversionPrice, AdvertisementStatus status,
            AdvertisementType advertisementType, Instant startedAt, Instant expiredAt, String landingUrl,
            SortedSet<AdvertisementTopic> topics, SortedSet<AdvertisementCategory> categories
    ) {
        Advertisement advertisement = new Advertisement();

        advertisement.advertiserId = advertiserId;
        advertisement.advertisementName = advertisementName;
        advertisement.budgetAmount = budgetAmount;
        advertisement.averageDailyBudget = averageDailyBudget;
        advertisement.impressionPrice = impressionPrice;
        advertisement.conversionPrice = conversionPrice;
        advertisement.status = status;
        advertisement.advertisementType = advertisementType;
        advertisement.createdAt = Instant.now();
        advertisement.startedAt = startedAt;
        advertisement.expiredAt = expiredAt;
        advertisement.landingUrl = landingUrl;
        advertisement.topics = topics;
        advertisement.categories = categories;

        return advertisement;
    }
}
