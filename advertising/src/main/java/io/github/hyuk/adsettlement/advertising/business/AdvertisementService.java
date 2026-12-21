package io.github.hyuk.adsettlement.advertising.business;

import io.github.hyuk.adsettlement.advertising.business.model.AdvertisementDetailResponseModel;
import io.github.hyuk.adsettlement.advertising.business.model.AdvertisementInfo;
import io.github.hyuk.adsettlement.advertising.business.model.AdvertisementResponseModel;
import io.github.hyuk.adsettlement.advertising.business.model.AdvertiserInfo;
import io.github.hyuk.adsettlement.advertising.business.model.CreativeInfo;
import io.github.hyuk.adsettlement.advertising.exception.AdvertisementNotFoundException;
import io.github.hyuk.adsettlement.advertising.implement.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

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
    private final AdvertisementUpdater advertisementUpdater;
    private final AdvertisementValidator advertisementValidator;
    private final AdvertiserValidator advertiserValidator;

    @Transactional
    public AdvertisementResponseModel register(
            Long advertiserId,
            String advertisementName,
            BigDecimal budgetAmount,
            BigDecimal averageDailyBudget,
            BigDecimal impressionPrice,
            BigDecimal conversionPrice,
            String status,
            String advertisementType,
            Instant startedAt,
            Instant expiredAt,
            String landingUrl,
            SortedSet<String> topics,
            SortedSet<String> categories
    ) {
        advertisementValidator.validateRegistrableStatus(status);
        advertisementValidator.validateTopics(topics);
        advertisementValidator.validateAverageDailyBudget(averageDailyBudget, conversionPrice);

        // 광고주 존재 확인 (없으면 AdvertiserNotFoundException)
        AdvertiserInfo advertiserInfo = advertiserReader.getById(advertiserId);

        advertiserValidator.validateNotBlocked(advertiserInfo);

        advertisementReader.validateNotExists(advertiserId, advertisementName);

        AdvertisementInfo advertisementInfo = advertisementAppender.append(
                advertiserId,
                advertisementName,
                budgetAmount,
                averageDailyBudget,
                impressionPrice,
                conversionPrice,
                status,
                advertisementType,
                startedAt,
                expiredAt,
                landingUrl,
                topics,
                categories
        );

        log.info("광고 등록. advertisementId={}, advertiserId={}, advertisementType={}, status={}, "
                        + "budgetAmount={}, averageDailyBudget={}, impressionPrice={}, conversionPrice={}, topics={}, categories={}",
                advertisementInfo.advertisementId(), advertisementInfo.advertiserId(),
                advertisementInfo.advertisementType(), advertisementInfo.status(),
                advertisementInfo.budgetAmount(), advertisementInfo.averageDailyBudget(),
                advertisementInfo.impressionPrice(), advertisementInfo.conversionPrice(),
                advertisementInfo.topics(), advertisementInfo.categories());

        return AdvertisementResponseModel.from(advertisementInfo);
    }

    @Transactional(readOnly = true)
    public AdvertisementDetailResponseModel getAdvertisement(Long advertisementId, Long advertiserId) {
        AdvertisementInfo advertisementInfo = advertisementReader.getAdvertisement(advertisementId);

        advertisementValidator.validateOwnedBy(advertisementInfo, advertiserId);

        AdvertiserInfo advertiserInfo = advertiserReader.getById(advertisementInfo.advertiserId());

        List<CreativeInfo> creativeInfoList = creativeReader.getCreativeList(advertisementInfo.advertisementId());

        return AdvertisementDetailResponseModel.from(advertisementInfo, advertiserInfo, creativeInfoList);
    }

    // 약관 위반 광고 중지 (관리자)
    @Transactional
    public void banAdvertisement(Long advertisementId) {
        advertisementUpdater.ban(advertisementId);

        log.info("광고 중지. advertisementId={}", advertisementId);
    }

    // 광고 중지 해제 (관리자). 바로 노출되지 않게 PAUSED로 돌린다
    @Transactional
    public void unbanAdvertisement(Long advertisementId) {
        advertisementUpdater.unban(advertisementId);

        log.info("광고 중지 해제. advertisementId={}", advertisementId);
    }

    // 일시 중지된 광고 재개
    @Transactional
    public void resumeAdvertisement(Long advertisementId, Long advertiserId) {
        AdvertisementInfo advertisementInfo = advertisementReader.getAdvertisement(advertisementId);

        advertisementValidator.validateOwnedBy(advertisementInfo, advertiserId);

        advertisementUpdater.resume(advertisementId);

        log.info("광고 재개. advertisementId={}", advertisementId);
    }

    @Transactional
    public void suspendAdvertisement(Long advertisementId) {
        boolean suspended = advertisementUpdater.suspend(advertisementId);

        if (suspended) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    log.error("광고 과금 연속 실패 후 광고 중지. advertisementId: {}", advertisementId);
                }
            });
        }
    }
}
