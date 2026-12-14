package io.github.hyuk.adsettlement.advertising.implement;

import io.github.hyuk.adsettlement.advertising.business.model.AdvertisementInfo;
import io.github.hyuk.adsettlement.advertising.exception.InvalidAdvertisementCategoryException;
import io.github.hyuk.adsettlement.advertising.exception.InvalidAdvertisementStatusException;
import io.github.hyuk.adsettlement.advertising.exception.InvalidAdvertisementTypeException;
import io.github.hyuk.adsettlement.advertising.persistence.Advertisement;
import io.github.hyuk.adsettlement.advertising.persistence.AdvertisementRepository;
import io.github.hyuk.adsettlement.advertising.persistence.enums.AdvertisementCategory;
import io.github.hyuk.adsettlement.advertising.persistence.enums.AdvertisementStatus;
import io.github.hyuk.adsettlement.advertising.persistence.enums.AdvertisementType;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.SortedSet;
import java.util.TreeSet;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class AdvertisementAppender {
    private final AdvertisementRepository advertisementRepository;

    public AdvertisementInfo append(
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
        Advertisement advertisement = Advertisement.create(
                advertiserId,
                advertisementName,
                budgetAmount,
                impressionPrice,
                conversionPrice,
                toStatus(status),
                toType(advertisementType),
                startedAt,
                expiredAt,
                landingUrl,
                toCategories(categories)
        );

        Advertisement savedAdvertisement = advertisementRepository.save(advertisement);

        return AdvertisementMapper.toInfo(savedAdvertisement);
    }

    private AdvertisementStatus toStatus(String status) {
        try {
            return AdvertisementStatus.valueOf(status);
        } catch (IllegalArgumentException exception) {
            throw new InvalidAdvertisementStatusException("잘못된 광고 상태값입니다.");
        }
    }

    private AdvertisementType toType(String advertisementType) {
        try {
            return AdvertisementType.valueOf(advertisementType);
        } catch (IllegalArgumentException exception) {
            throw new InvalidAdvertisementTypeException("잘못된 광고 타입입니다.");
        }
    }

    // 빈 목록은 "해당하는 민감 카테고리 없음"(일반 광고)이라 그대로 빈 집합으로 저장한다
    private SortedSet<AdvertisementCategory> toCategories(SortedSet<String> categories) {
        try {
            return categories.stream()
                    .map(AdvertisementCategory::valueOf)
                    .collect(Collectors.toCollection(TreeSet::new));
        } catch (IllegalArgumentException exception) {
            throw new InvalidAdvertisementCategoryException("잘못된 광고 카테고리입니다.");
        }
    }
}
