package io.github.hyuk.adsettlement.advertising.business;

import io.github.hyuk.adsettlement.advertising.business.model.AdvertisementInfo;
import io.github.hyuk.adsettlement.advertising.business.model.CreativeInfo;
import io.github.hyuk.adsettlement.advertising.business.model.CreativeResponseModel;
import io.github.hyuk.adsettlement.advertising.implement.AdvertisementReader;
import io.github.hyuk.adsettlement.advertising.implement.AdvertisementValidator;
import io.github.hyuk.adsettlement.advertising.implement.CreativeAppender;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class CreativeService {
    private final AdvertisementReader advertisementReader;
    private final CreativeAppender creativeAppender;
    private final AdvertisementValidator advertisementValidator;

    @Transactional
    public CreativeResponseModel register(Long advertisementId, Long advertiserId, String size, String imageUrl) {
        // 광고 존재 확인 (없으면 AdvertisementNotFoundException → 404)
        // - FK 제약도 막아 주지만, 그대로 두면 500으로 응답하므로 먼저 확인한다
        AdvertisementInfo advertisementInfo = advertisementReader.getAdvertisement(advertisementId);

        advertisementValidator.validateOwnedBy(advertisementInfo, advertiserId);

        CreativeInfo creativeInfo = creativeAppender.append(advertisementId, size, imageUrl);

        log.info("소재 등록. creativeId={}, advertisementId={}, size={}",
                creativeInfo.creativeId(), creativeInfo.advertisementId(), creativeInfo.size());

        return CreativeResponseModel.from(creativeInfo);
    }
}
