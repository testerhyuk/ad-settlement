package io.github.hyuk.adsettlement.adapter.bidding;

import io.github.hyuk.adsettlement.advertising.business.AdvertisementQueryService;
import io.github.hyuk.adsettlement.bidding.business.model.AdvertisementCandidate;
import io.github.hyuk.adsettlement.bidding.business.port.AdvertisementCandidatesQueryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class AdvertisementCandidatesQueryAdapter implements AdvertisementCandidatesQueryPort {
    private final AdvertisementQueryService advertisementQueryService;

    @Override
    public List<AdvertisementCandidate> findCandidates(
            List<String> blockedCategories,
            List<String> formats,
            List<String> sizes
    ) {
        return advertisementQueryService.findCandidates(
                    blockedCategories,
                    formats,
                    sizes
                )
                .stream()
                .map(ad -> new AdvertisementCandidate(
                        ad.advertisementId(),
                        ad.advertiserId(),
                        ad.advertisementName(),
                        ad.budgetAmount(),
                        ad.impressionPrice(),
                        ad.conversionPrice(),
                        ad.status(),
                        ad.advertisementType(),
                        ad.createdAt(),
                        ad.startedAt(),
                        ad.expiredAt(),
                        ad.landingUrl(),
                        ad.topics(),
                        ad.averageDailyBudget(),
                        ad.creatives().stream()
                                .map(cr -> {
                                    return new AdvertisementCandidate.CreativeInfo(
                                            cr.creativeId(),
                                            cr.format(),
                                            cr.size(),
                                            cr.imageUrl()
                                    );
                                }).toList()
                ))
                .toList();
    }
}
