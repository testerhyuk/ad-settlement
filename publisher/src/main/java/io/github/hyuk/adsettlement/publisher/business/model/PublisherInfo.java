package io.github.hyuk.adsettlement.publisher.business.model;

import java.time.Instant;
import java.util.SortedSet;

public record PublisherInfo(
        Long publisherId,
        String publisherName,
        String siteUrl,
        String status,
        boolean verified,
        SortedSet<String> topics,
        SortedSet<String> blockedCategories,
        SortedSet<String> blockedDomains,
        Instant createdAt,
        Instant updatedAt
) {
}
