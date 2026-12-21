package io.github.hyuk.adsettlement.publisher.implement;

import io.github.hyuk.adsettlement.publisher.business.model.PublisherInfo;
import io.github.hyuk.adsettlement.publisher.persistence.Publisher;

import java.util.TreeSet;
import java.util.stream.Collectors;

final class PublisherMapper {
    private PublisherMapper() {}

    static PublisherInfo toInfo(Publisher publisher) {
        return new PublisherInfo(
                publisher.getPublisherId(),
                publisher.getPublisherName(),
                publisher.getSiteUrl(),
                publisher.getStatus().name(),
                publisher.isVerified(),
                publisher.getTopics().stream()
                        .map(String::valueOf)
                        .collect(Collectors.toCollection(TreeSet::new)),
                publisher.getBlockedCategories().stream()
                        .map(String::valueOf)
                        .collect(Collectors.toCollection(TreeSet::new)),
                publisher.getBlockedDomains(),
                publisher.getCreatedAt(),
                publisher.getUpdatedAt()
        );
    }
}
