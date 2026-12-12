package io.github.hyuk.adsettlement.adapter.advertisement;

import io.github.hyuk.adsettlement.adevent.business.port.AdvertisementQueryPort;
import io.github.hyuk.adsettlement.advertising.business.AdvertisementQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AdEventAdvertisementQueryAdapter implements AdvertisementQueryPort {
    private final AdvertisementQueryService advertisementQueryService;

    @Override
    public Long getAdvertiserIdByAdvertisementId(Long advertisementId) {
        return advertisementQueryService.getAdvertiserIdByAdvertisementId(advertisementId);
    }
}
