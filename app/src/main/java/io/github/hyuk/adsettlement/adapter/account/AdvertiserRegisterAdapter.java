package io.github.hyuk.adsettlement.adapter.account;

import io.github.hyuk.adsettlement.account.business.port.AdvertiserRegisterPort;
import io.github.hyuk.adsettlement.advertising.business.AdvertiserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AdvertiserRegisterAdapter implements AdvertiserRegisterPort {
    private final AdvertiserService advertiserService;

    @Override
    public Long register(String advertiserName, String businessRegistrationNumber) {
        return advertiserService.register(advertiserName, businessRegistrationNumber).advertiserId();
    }
}
