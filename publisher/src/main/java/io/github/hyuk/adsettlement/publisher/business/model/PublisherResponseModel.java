package io.github.hyuk.adsettlement.publisher.business.model;

import java.time.Instant;
import java.util.SortedSet;

public record PublisherResponseModel(
        Long publisherId,
        String publisherName,
        String siteUrl,
        String status,
        SortedSet<String> topics,
        SortedSet<String> blockedCategories,
        SortedSet<String> blockedDomains,
        Instant createdAt,
        Instant updatedAt
) {
    public static PublisherResponseModel from(PublisherInfo publisherInfo) {
        return new PublisherResponseModel(
                publisherInfo.publisherId(),
                publisherInfo.publisherName(),
                publisherInfo.siteUrl(),
                publisherInfo.status(),
                publisherInfo.topics(),
                publisherInfo.blockedCategories(),
                publisherInfo.blockedDomains(),
                publisherInfo.createdAt(),
                publisherInfo.updatedAt()
        );
    }
}
