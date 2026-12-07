package io.github.hyuk.adsettlement.billing.business.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "billing.reservation")
public record ReservationProperties(
        Long expirationDuration
) {
}
