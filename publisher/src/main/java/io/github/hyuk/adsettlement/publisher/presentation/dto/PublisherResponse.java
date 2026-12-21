package io.github.hyuk.adsettlement.publisher.presentation.dto;

import io.github.hyuk.adsettlement.publisher.business.model.PublisherResponseModel;

import java.time.Instant;
import java.util.SortedSet;

public record PublisherResponse(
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
    public static PublisherResponse from(PublisherResponseModel publisher) {
        return new PublisherResponse(
                publisher.publisherId(),
                publisher.publisherName(),
                publisher.siteUrl(),
                publisher.status(),
                publisher.topics(),
                publisher.blockedCategories(),
                publisher.blockedDomains(),
                publisher.createdAt(),
                publisher.updatedAt()
        );
    }
}
