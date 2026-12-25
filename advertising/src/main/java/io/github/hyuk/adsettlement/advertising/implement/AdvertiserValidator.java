package io.github.hyuk.adsettlement.advertising.implement;

import io.github.hyuk.adsettlement.advertising.business.model.AdvertiserInfo;
import io.github.hyuk.adsettlement.advertising.exception.AdvertiserBlockedException;
import io.github.hyuk.adsettlement.advertising.persistence.enums.AdvertiserStatus;
import org.springframework.stereotype.Component;

@Component
public class AdvertiserValidator {
    public void validateNotBlocked(AdvertiserInfo advertiserInfo) {
        if (AdvertiserStatus.BLOCKED.name().equals(advertiserInfo.status())) {
            throw new AdvertiserBlockedException("차단된 광고주입니다.");
        }
    }
}
