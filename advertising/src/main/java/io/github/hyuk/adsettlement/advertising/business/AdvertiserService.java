package io.github.hyuk.adsettlement.advertising.business;

import io.github.hyuk.adsettlement.advertising.business.model.AdvertisementInfo;
import io.github.hyuk.adsettlement.advertising.business.model.AdvertiserDetailResponseModel;
import io.github.hyuk.adsettlement.advertising.business.model.AdvertiserInfo;
import io.github.hyuk.adsettlement.advertising.business.model.AdvertiserResponseModel;
import io.github.hyuk.adsettlement.advertising.implement.AdvertisementReader;
import io.github.hyuk.adsettlement.advertising.implement.AdvertiserAppender;
import io.github.hyuk.adsettlement.advertising.implement.AdvertiserReader;
import io.github.hyuk.adsettlement.advertising.implement.AdvertiserUpdater;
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
    private final AdvertiserUpdater advertiserUpdater;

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

    // 약관 위반 광고주 차단 (관리자)
    // - 소속 광고의 상태는 바꾸지 않는다. 그래야 차단을 풀었을 때 광고마다 원래 상태로 돌아온다
    @Transactional
    public void blockAdvertiser(Long advertiserId) {
        advertiserUpdater.block(advertiserId);

        log.info("advertiser blocked. advertiserId={}", advertiserId);
    }

    @Transactional
    public void unblockAdvertiser(Long advertiserId) {
        advertiserUpdater.unblock(advertiserId);

        log.info("advertiser unblocked. advertiserId={}", advertiserId);
    }
}
