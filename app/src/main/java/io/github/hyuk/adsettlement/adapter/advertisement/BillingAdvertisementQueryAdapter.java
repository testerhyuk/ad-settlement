package io.github.hyuk.adsettlement.adapter.advertisement;

import io.github.hyuk.adsettlement.advertising.business.AdvertisementQueryService;
import io.github.hyuk.adsettlement.billing.business.port.AdvertisementQueryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
@RequiredArgsConstructor
public class BillingAdvertisementQueryAdapter implements AdvertisementQueryPort {
    private final AdvertisementQueryService advertisementQueryService;

    @Override
    public Long getAdvertiserId(Long advertisementId) {
        return advertisementQueryService.getAdvertiserIdByAdvertisementId(advertisementId);
    }

    @Override
    public int deduct(Long advertisementId, BigDecimal deductionAmount) {
        return advertisementQueryService.deduct(advertisementId, deductionAmount);
    }

    @Override
    public void restore(Long advertisementId, BigDecimal restoreAmount) {
        advertisementQueryService.restore(advertisementId, restoreAmount);
    }
}
