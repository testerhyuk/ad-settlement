package io.github.hyuk.adsettlement.billing.business;

import io.github.hyuk.adsettlement.billing.business.model.AdvertisementSpend;
import io.github.hyuk.adsettlement.billing.implement.BillingReader;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
public class BillingQueryService {
    private final BillingReader billingReader;

    @Transactional(readOnly = true)
    public List<AdvertisementSpend> getSpends(List<Long> advertisementIds, Instant now) {
        return billingReader.sumSpends(advertisementIds, now);
    }
}
