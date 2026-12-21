package io.github.hyuk.adsettlement.advertising.implement;

import io.github.hyuk.adsettlement.advertising.business.model.AdvertisementInfo;
import io.github.hyuk.adsettlement.advertising.persistence.Advertisement;

import java.util.TreeSet;
import java.util.stream.Collectors;

final class AdvertisementMapper {
    private AdvertisementMapper() {}

    static AdvertisementInfo toInfo(Advertisement advertisement) {
        return new AdvertisementInfo(
                advertisement.getAdvertisementId(),
                advertisement.getAdvertiserId(),
                advertisement.getAdvertisementName(),
                advertisement.getBudgetAmount(),
                advertisement.getAverageDailyBudget(),
                advertisement.getImpressionPrice(),
                advertisement.getConversionPrice(),
                advertisement.getStatus().name(),
                advertisement.getAdvertisementType().name(),
                advertisement.getCreatedAt(),
                advertisement.getStartedAt(),
                advertisement.getExpiredAt(),
                advertisement.getLandingUrl(),
                advertisement.getTopics().stream()
                        .map(String::valueOf)
                        .collect(Collectors.toCollection(TreeSet::new)),
                advertisement.getCategories().stream()
                        .map(String::valueOf)
                        .collect(Collectors.toCollection(TreeSet::new))
        );
    }
}
