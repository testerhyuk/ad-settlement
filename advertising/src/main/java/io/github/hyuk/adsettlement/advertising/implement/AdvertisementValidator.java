package io.github.hyuk.adsettlement.advertising.implement;

import io.github.hyuk.adsettlement.advertising.business.model.AdvertisementInfo;
import io.github.hyuk.adsettlement.advertising.exception.AdvertisementOwnerMismatchException;
import io.github.hyuk.adsettlement.advertising.exception.InvalidAdvertisementStatusException;
import io.github.hyuk.adsettlement.advertising.exception.InvalidAdvertisementTopicException;
import io.github.hyuk.adsettlement.advertising.exception.InvalidAverageDailyBudgetException;
import io.github.hyuk.adsettlement.advertising.persistence.enums.AdvertisementStatus;
import io.github.hyuk.adsettlement.advertising.persistence.enums.AdvertisementTopic;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Set;
import java.util.SortedSet;

@Component
public class AdvertisementValidator {
    private static final int MAX_TOPICS = 2;

    // 시스템이나 관리자만 바꿀 수 있는 상태
    private static final Set<String> NOT_REGISTRABLE_STATUSES = Set.of(
            AdvertisementStatus.SUSPENDED.name(),
            AdvertisementStatus.BANNED.name()
    );

    public void validateOwnedBy(AdvertisementInfo advertisementInfo, Long advertiserId) {
        if (!advertisementInfo.advertiserId().equals(advertiserId)) {
            throw new AdvertisementOwnerMismatchException(
                    "해당 광고주의 광고가 아닙니다. advertiserId=" + advertiserId
                            + ", advertisementId=" + advertisementInfo.advertisementId()
            );
        }
    }

    public void validateTopics(SortedSet<String> topics) {
        if (topics.isEmpty() || topics.size() > MAX_TOPICS) {
            throw new InvalidAdvertisementTopicException("광고 주제는 1개 이상 2개 이하로 골라야 합니다.");
        }

        try {
            for (String topic : topics) {
                AdvertisementTopic.valueOf(topic);
            }
        } catch (IllegalArgumentException exception) {
            throw new InvalidAdvertisementTopicException("잘못된 광고 주제입니다.");
        }
    }

    // 전환 단가보다 작으면 전환 한 건만으로 하루 한도를 넘어, 다음 날까지 노출이 크게 줄어든다
    public void validateAverageDailyBudget(BigDecimal averageDailyBudget, BigDecimal conversionPrice) {
        if (averageDailyBudget.compareTo(conversionPrice) < 0) {
            throw new InvalidAverageDailyBudgetException("평균 일일예산은 전환 단가 이상이어야 합니다.");
        }
    }

    public void validateRegistrableStatus(String status) {
        if (NOT_REGISTRABLE_STATUSES.contains(status)) {
            throw new InvalidAdvertisementStatusException("등록할 수 없는 광고 상태값입니다.");
        }
    }
}
