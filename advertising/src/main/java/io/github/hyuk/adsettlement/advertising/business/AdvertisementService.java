package io.github.hyuk.adsettlement.advertising.business;

import io.github.hyuk.adsettlement.advertising.business.model.AdvertisementDetailResponseModel;
import io.github.hyuk.adsettlement.advertising.business.model.AdvertisementInfo;
import io.github.hyuk.adsettlement.advertising.business.model.AdvertisementResponseModel;
import io.github.hyuk.adsettlement.advertising.business.model.AdvertiserInfo;
import io.github.hyuk.adsettlement.advertising.business.model.CreativeInfo;
import io.github.hyuk.adsettlement.advertising.implement.AdvertisementAppender;
import io.github.hyuk.adsettlement.advertising.implement.AdvertisementReader;
import io.github.hyuk.adsettlement.advertising.implement.AdvertiserReader;
import io.github.hyuk.adsettlement.advertising.implement.CreativeReader;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.SortedSet;

@Slf4j
@Service
@RequiredArgsConstructor
public class AdvertisementService {
    private final AdvertisementReader advertisementReader;
    private final AdvertisementAppender advertisementAppender;
    private final AdvertiserReader advertiserReader;
    private final CreativeReader creativeReader;

    @Transactional
    public AdvertisementResponseModel register(
            Long advertiserId,
            String advertisementName,
            BigDecimal budgetAmount,
            BigDecimal impressionPrice,
            BigDecimal conversionPrice,
            String status,
            String advertisementType,
            Instant startedAt,
            Instant expiredAt,
            String landingUrl,
            SortedSet<String> categories
    ) {
        // 광고주 존재 확인 (없으면 AdvertiserNotFoundException)
        advertiserReader.getById(advertiserId);

        advertisementReader.validateNotExists(advertiserId, advertisementName);

        AdvertisementInfo advertisementInfo = advertisementAppender.append(
                advertiserId,
                advertisementName,
                budgetAmount,
                impressionPrice,
                conversionPrice,
                status,
                advertisementType,
                startedAt,
                expiredAt,
                landingUrl,
                categories
        );

        log.info("advertisement registered. advertisementId={}, advertiserId={}, advertisementType={}, status={}, "
                        + "budgetAmount={}, impressionPrice={}, conversionPrice={}, categories={}",
                advertisementInfo.advertisementId(), advertisementInfo.advertiserId(),
                advertisementInfo.advertisementType(), advertisementInfo.status(),
                advertisementInfo.budgetAmount(), advertisementInfo.impressionPrice(),
                advertisementInfo.conversionPrice(), advertisementInfo.categories());

        return AdvertisementResponseModel.from(advertisementInfo);
    }

    @Transactional(readOnly = true)
    public AdvertisementDetailResponseModel getAdvertisement(Long advertisementId) {
        AdvertisementInfo advertisementInfo = advertisementReader.getAdvertisement(advertisementId);

        AdvertiserInfo advertiserInfo = advertiserReader.getById(advertisementInfo.advertiserId());

        List<CreativeInfo> creativeInfoList = creativeReader.getCreativeList(advertisementInfo.advertisementId());

        return AdvertisementDetailResponseModel.from(advertisementInfo, advertiserInfo, creativeInfoList);
    }
}
