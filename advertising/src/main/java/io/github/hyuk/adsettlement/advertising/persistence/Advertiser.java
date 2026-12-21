package io.github.hyuk.adsettlement.advertising.persistence;

import io.github.hyuk.adsettlement.advertising.persistence.enums.AdvertiserStatus;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Entity
@Table(name = "advertiser")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
public class Advertiser {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "advertiser_id")
    private Long advertiserId;
    @Column(name = "advertiser_name", nullable = false, length = 100)
    private String advertiserName;
    @Column(
            name = "business_registration_number",
            nullable = false,
            unique = true,
            length = 10
    )
    private String businessRegistrationNumber;
    @Column(name = "status", nullable = false, length = 20)
    @Enumerated(EnumType.STRING)
    private AdvertiserStatus status;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    public static Advertiser create(String advertiserName, String businessRegistrationNumber) {
        Advertiser advertiser = new Advertiser();

        advertiser.advertiserName = advertiserName;
        advertiser.businessRegistrationNumber = businessRegistrationNumber;
        advertiser.status = AdvertiserStatus.ACTIVE;
        advertiser.createdAt = Instant.now();

        return advertiser;
    }

    public void block() {
        this.status = AdvertiserStatus.BLOCKED;
    }

    public void unblock() {
        this.status = AdvertiserStatus.ACTIVE;
    }
}
