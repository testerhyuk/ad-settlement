package io.github.hyuk.adsettlement.adapter.advertisement;

import io.github.hyuk.adsettlement.advertising.business.AdvertisementBudgetService;
import io.github.hyuk.adsettlement.advertising.business.AdvertisementQueryService;
import io.github.hyuk.adsettlement.advertising.business.AdvertisementService;
import io.github.hyuk.adsettlement.billing.business.port.AdvertisementQueryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
@RequiredArgsConstructor
public class BillingAdvertisementQueryAdapter implements AdvertisementQueryPort {
    private final AdvertisementQueryService advertisementQueryService;
    private final AdvertisementBudgetService advertisementBudgetService;
    private final AdvertisementService advertisementService;

    @Override
    public Long getAdvertiserId(Long advertisementId) {
        return advertisementQueryService.getAdvertiserIdByAdvertisementId(advertisementId);
    }

    @Override
    public int deduct(Long advertisementId, BigDecimal deductionAmount) {
        return advertisementBudgetService.deduct(advertisementId, deductionAmount);
    }

    @Override
    public void restore(Long advertisementId, BigDecimal restoreAmount) {
        advertisementBudgetService.restore(advertisementId, restoreAmount);
    }

    @Override
    public void suspend(Long advertisementId) {
        advertisementService.suspendAdvertisement(advertisementId);
    }
}
