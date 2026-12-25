package io.github.hyuk.adsettlement.adevent.business.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "ad-event.hide")
public record AdHideProperties(
        Duration duration
) {
}
