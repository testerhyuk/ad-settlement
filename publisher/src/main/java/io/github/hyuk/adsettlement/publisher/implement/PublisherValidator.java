package io.github.hyuk.adsettlement.publisher.implement;

import io.github.hyuk.adsettlement.publisher.business.model.PublisherInfo;
import io.github.hyuk.adsettlement.publisher.exception.*;
import io.github.hyuk.adsettlement.publisher.persistence.enums.BlockedCategory;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.SortedSet;

@Component
@RequiredArgsConstructor
public class PublisherValidator {
    private final DomainNormalizer domainNormalizer;

    public void validateVerified(PublisherInfo publisherInfo) {
        if (!publisherInfo.verified()) {
            throw new PublisherNotVerifiedException("광고를 받을 수 없는 퍼블리셔입니다.");
        }
    }

    public void validateBlockedCategories(SortedSet<String> blockedCategories) {
        if (blockedCategories.isEmpty()) {
            return;
        }

        try {
            for (String category: blockedCategories) {
                BlockedCategory.valueOf(category);
            }
        } catch (IllegalArgumentException exception) {
            throw new InvalidBlockedCategoryException("잘못된 카테고리입니다.");
        }
    }

    public void validateBlockedDomains(SortedSet<String> blockedDomains) {
        if (blockedDomains.isEmpty()) {
            return;
        }

        if (blockedDomains.size() > 500) {
            throw new BlockedDomainsExceededException("차단 도메인 제한은 500개가 최대입니다.");
        }
    }

    public void validateOrigin(PublisherInfo publisherInfo, String origin) {
        String message = "허용되지 않은 요청 출처입니다. publisherId=" + publisherInfo.publisherId()
                + ", origin=" + origin;

        String requestHost = domainNormalizer.extractHost(origin)
                .orElseThrow(() -> new OriginMismatchException(message));

        String siteHost = domainNormalizer.extractHost(publisherInfo.siteUrl())
                .orElseThrow(() -> new OriginMismatchException(message));

        if (!requestHost.equals(siteHost)) {
            throw new OriginMismatchException(message);
        }
    }
}
