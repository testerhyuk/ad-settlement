package io.github.hyuk.adsettlement.advertising.business;

import io.github.hyuk.adsettlement.advertising.business.model.AdvertisementInfo;
import io.github.hyuk.adsettlement.advertising.business.model.AdvertiserDetailResponseModel;
import io.github.hyuk.adsettlement.advertising.business.model.AdvertiserInfo;
import io.github.hyuk.adsettlement.advertising.business.model.AdvertiserResponseModel;
import io.github.hyuk.adsettlement.advertising.implement.AdvertisementReader;
import io.github.hyuk.adsettlement.advertising.implement.AdvertiserAppender;
import io.github.hyuk.adsettlement.advertising.implement.AdvertiserReader;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class AdvertiserService {
    private final AdvertiserReader advertiserReader;
    private final AdvertiserAppender advertiserAppender;
    private final AdvertisementReader advertisementReader;

    // 광고주 등록
    @Transactional
    public AdvertiserResponseModel register(String advertiserName, String businessRegistrationNumber) {
        advertiserReader.validateNotExists(businessRegistrationNumber);

        AdvertiserInfo advertiserInfo = advertiserAppender.append(advertiserName, businessRegistrationNumber);

        log.info("advertiser registered. advertiserId={}", advertiserInfo.advertiserId());

        return AdvertiserResponseModel.from(advertiserInfo);
    }

    // 광고주 조회
    public AdvertiserResponseModel getAdvertiser(Long advertiserId) {
        AdvertiserInfo advertiserInfo = advertiserReader.getById(advertiserId);

        return AdvertiserResponseModel.from(advertiserInfo);
    }

    // 광고주로 모든 광고 포함 조회
    @Transactional(readOnly = true)
    public AdvertiserDetailResponseModel getAdvertiserWithAdvertisementList(Long advertiserId) {
        AdvertiserInfo advertiserInfo = advertiserReader.getById(advertiserId);

        List<AdvertisementInfo> advertisementInfoList =
                advertisementReader.getAdvertisementList(advertiserInfo.advertiserId());

        return AdvertiserDetailResponseModel.from(advertiserInfo, advertisementInfoList);
    }
}
