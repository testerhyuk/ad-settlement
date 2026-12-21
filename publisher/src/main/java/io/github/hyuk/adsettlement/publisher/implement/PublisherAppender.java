package io.github.hyuk.adsettlement.publisher.implement;

import io.github.hyuk.adsettlement.publisher.business.model.PublisherInfo;
import io.github.hyuk.adsettlement.publisher.exception.DuplicateSiteUrlException;
import io.github.hyuk.adsettlement.publisher.persistence.Publisher;
import io.github.hyuk.adsettlement.publisher.persistence.PublisherRepository;
import io.github.hyuk.adsettlement.publisher.persistence.enums.BlockedCategory;
import io.github.hyuk.adsettlement.publisher.persistence.enums.PublisherTopic;
import lombok.RequiredArgsConstructor;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;

import java.util.SortedSet;
import java.util.TreeSet;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class PublisherAppender {
    private static final String UNIQUE_SITE_URL_CONSTRAINT = "publisher_site_url_key";

    private final PublisherRepository publisherRepository;

    public PublisherInfo append(
            String publisherName,
            String siteUrl,
            SortedSet<String> topics,
            SortedSet<String> blockedCategories,
            SortedSet<String> blockedDomains
    ) {
        SortedSet<PublisherTopic> publisherTopics = topics.stream()
                .map(PublisherTopic::valueOf)
                .collect(Collectors.toCollection(TreeSet::new));

        SortedSet<BlockedCategory> categories = blockedCategories.stream()
                .map(BlockedCategory::valueOf)
                .collect(Collectors.toCollection(TreeSet::new));

        Publisher publisher = Publisher.create(
                publisherName,
                siteUrl,
                publisherTopics,
                categories,
                blockedDomains
        );

        try {
            Publisher savedPublisher = publisherRepository.saveAndFlush(publisher);

            return PublisherMapper.toInfo(savedPublisher);
        } catch (DataIntegrityViolationException exception) {
            if (isViolationOf(exception)) {
                throw new DuplicateSiteUrlException("이미 등록된 퍼블리셔입니다.");
            }

            throw exception;
        }
    }

    private boolean isViolationOf(Throwable ex) {
        while (ex != null) {
            if (ex instanceof ConstraintViolationException exception) {
                return UNIQUE_SITE_URL_CONSTRAINT.equals(exception.getConstraintName());
            }

            ex = ex.getCause();
        }

        return false;
    }
}
