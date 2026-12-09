package io.github.hyuk.adsettlement.advertising.business;

import io.github.hyuk.adsettlement.advertising.business.model.AdvertisementCandidate;
import io.github.hyuk.adsettlement.advertising.business.properties.PurchaseConversionLimitProperties;
import io.github.hyuk.adsettlement.advertising.exception.AdvertisementNotFoundException;
import io.github.hyuk.adsettlement.advertising.persistence.AdvertisementRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdvertisementQueryService {
    private final AdvertisementRepository advertisementRepository;
    private final PurchaseConversionLimitProperties purchaseConversionLimitProperties;

    public List<AdvertisementCandidate> findCandidates() {
        return advertisementRepository
                .findCandidates(Instant.now(), purchaseConversionLimitProperties.purchaseMaxBillingCount())
                .stream()
                .map(AdvertisementCandidate::from)
                .toList();
    }

    public Long getAdvertiserIdByAdvertisementId(Long advertisementId) {
        return advertisementRepository.findById(advertisementId)
                .orElseThrow(() -> new AdvertisementNotFoundException("해당 광고가 존재하지 않습니다."))
                .getAdvertiser().getAdvertiserId();
    }

    @Transactional
    public int deduct(Long advertisementId, BigDecimal deductionAmount) {
        return advertisementRepository.deductBudget(advertisementId, deductionAmount);
    }
}
