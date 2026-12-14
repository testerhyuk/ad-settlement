package io.github.hyuk.adsettlement.advertising.business;

import io.github.hyuk.adsettlement.advertising.business.model.AdvertisementCandidate;
import io.github.hyuk.adsettlement.advertising.business.properties.PurchaseConversionLimitProperties;
import io.github.hyuk.adsettlement.advertising.implement.AdvertisementReader;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdvertisementQueryService {
    private final AdvertisementReader advertisementReader;
    private final PurchaseConversionLimitProperties purchaseConversionLimitProperties;

    public List<AdvertisementCandidate> findCandidates() {
        return advertisementReader
                .findCandidates(Instant.now(), purchaseConversionLimitProperties.purchaseMaxBillingCount())
                .stream()
                .map(AdvertisementCandidate::from)
                .toList();
    }

    public Long getAdvertiserIdByAdvertisementId(Long advertisementId) {
        return advertisementReader.getAdvertisement(advertisementId).advertiserId();
    }
}
