package io.github.hyuk.adsettlement.advertising.implement;

import io.github.hyuk.adsettlement.advertising.exception.AdvertiserNotFoundException;
import io.github.hyuk.adsettlement.advertising.persistence.Advertiser;
import io.github.hyuk.adsettlement.advertising.persistence.AdvertiserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AdvertiserUpdater {
    private final AdvertiserRepository advertiserRepository;

    public void block(Long advertiserId) {
        getAdvertiser(advertiserId).block();
    }

    public void unblock(Long advertiserId) {
        getAdvertiser(advertiserId).unblock();
    }

    private Advertiser getAdvertiser(Long advertiserId) {
        return advertiserRepository.findById(advertiserId)
                .orElseThrow(() -> new AdvertiserNotFoundException("존재하지 않는 광고주입니다."));
    }
}
