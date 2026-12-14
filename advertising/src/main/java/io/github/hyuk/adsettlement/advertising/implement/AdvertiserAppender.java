package io.github.hyuk.adsettlement.advertising.implement;

import io.github.hyuk.adsettlement.advertising.business.model.AdvertiserInfo;
import io.github.hyuk.adsettlement.advertising.persistence.Advertiser;
import io.github.hyuk.adsettlement.advertising.persistence.AdvertiserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AdvertiserAppender {
    private final AdvertiserRepository advertiserRepository;

    public AdvertiserInfo append(String advertiserName, String businessRegistrationNumber) {
        Advertiser advertiser = Advertiser.create(advertiserName, businessRegistrationNumber);

        Advertiser savedAdvertiser = advertiserRepository.save(advertiser);

        return AdvertiserMapper.toInfo(savedAdvertiser);
    }
}
