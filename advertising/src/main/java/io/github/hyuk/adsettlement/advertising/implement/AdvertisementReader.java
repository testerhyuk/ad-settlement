package io.github.hyuk.adsettlement.advertising.implement;

import io.github.hyuk.adsettlement.advertising.business.model.AdvertisementInfo;
import io.github.hyuk.adsettlement.advertising.exception.AdvertisementNotFoundException;
import io.github.hyuk.adsettlement.advertising.exception.DuplicateAdvertisementNameException;
import io.github.hyuk.adsettlement.advertising.persistence.Advertisement;
import io.github.hyuk.adsettlement.advertising.persistence.AdvertisementRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;

@Component
@RequiredArgsConstructor
public class AdvertisementReader {
    private final AdvertisementRepository advertisementRepository;

    public void validateNotExists(Long advertiserId, String advertisementName) {
        if (advertisementRepository.existsByAdvertiserIdAndAdvertisementName(advertiserId, advertisementName)) {
            throw new DuplicateAdvertisementNameException("이미 등록된 광고입니다.");
        }
    }

    public AdvertisementInfo getAdvertisement(Long advertisementId) {
        Advertisement advertisement = advertisementRepository.findById(advertisementId)
                .orElseThrow(() -> new AdvertisementNotFoundException(
                        "존재하지 않는 광고입니다. advertisementId=" + advertisementId
                ));

        return AdvertisementMapper.toInfo(advertisement);
    }

    public List<AdvertisementInfo> getAdvertisementList(Long advertiserId) {
        return advertisementRepository.findAllByAdvertiserId(advertiserId)
                .stream()
                .map(AdvertisementMapper::toInfo)
                .toList();
    }

    public List<AdvertisementInfo> findCandidates(
            Instant now,
            List<String> blockedCategories,
            List<String> formats,
            List<String> sizes
    ) {
        return advertisementRepository.findCandidates(
                    now,
                    blockedCategories.toArray(String[]::new),
                    formats,
                    sizes
                )
                .stream()
                .map(AdvertisementMapper::toInfo)
                .toList();
    }
}
