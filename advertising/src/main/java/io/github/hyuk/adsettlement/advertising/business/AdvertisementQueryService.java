package io.github.hyuk.adsettlement.advertising.business;

import io.github.hyuk.adsettlement.advertising.business.model.AdvertisementCandidate;
import io.github.hyuk.adsettlement.advertising.business.model.AdvertisementInfo;
import io.github.hyuk.adsettlement.advertising.business.model.CreativeInfo;
import io.github.hyuk.adsettlement.advertising.implement.AdvertisementReader;
import io.github.hyuk.adsettlement.advertising.implement.CreativeReader;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdvertisementQueryService {
    private final AdvertisementReader advertisementReader;
    private final CreativeReader creativeReader;

    public List<AdvertisementCandidate> findCandidates(
            List<String> blockedCategories,
            List<String> formats,
            List<String> sizes
    ) {
        List<AdvertisementInfo> advertisements = advertisementReader.findCandidates(
                Instant.now(),
                blockedCategories,
                formats,
                sizes
        );

        List<Long> advertisementIds = advertisements.stream()
                .map(AdvertisementInfo::advertisementId)
                .toList();

        Map<Long, List<CreativeInfo>> creativesByAdvertisementId = creativeReader.getSatisfiedCandidates(
                advertisementIds,
                formats,
                sizes
        )
            .stream()
            .collect(Collectors.groupingBy(CreativeInfo::advertisementId));

        return advertisements.stream()
                .map(ad -> AdvertisementCandidate.from(
                        ad,
                        creativesByAdvertisementId.get(ad.advertisementId())
                )).toList();
    }

    public Long getAdvertiserIdByAdvertisementId(Long advertisementId) {
        return advertisementReader.getAdvertisement(advertisementId).advertiserId();
    }
}
