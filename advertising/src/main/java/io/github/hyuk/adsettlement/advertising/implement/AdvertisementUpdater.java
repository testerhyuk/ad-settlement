package io.github.hyuk.adsettlement.advertising.implement;

import io.github.hyuk.adsettlement.advertising.persistence.AdvertisementRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AdvertisementUpdater {
    private final AdvertisementRepository advertisementRepository;

    public boolean suspend(Long advertisementId) {
        return advertisementRepository.suspend(advertisementId) > 0;
    }
}
