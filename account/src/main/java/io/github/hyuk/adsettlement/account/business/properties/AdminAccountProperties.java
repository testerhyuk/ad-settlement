package io.github.hyuk.adsettlement.account.business.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "account.admin")
public record AdminAccountProperties(
        String loginId,
        String password
) {
    public boolean isEmpty() {
        return loginId == null || loginId.isBlank() || password == null || password.isBlank();
    }
}
