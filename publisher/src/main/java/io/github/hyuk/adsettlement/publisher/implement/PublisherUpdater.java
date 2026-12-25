package io.github.hyuk.adsettlement.publisher.implement;

import io.github.hyuk.adsettlement.publisher.business.model.PublisherInfo;
import io.github.hyuk.adsettlement.publisher.exception.InvalidBlockedCategoryException;
import io.github.hyuk.adsettlement.publisher.exception.InvalidPublisherStatusException;
import io.github.hyuk.adsettlement.publisher.exception.InvalidPublisherTopicException;
import io.github.hyuk.adsettlement.publisher.exception.PublisherIdNotFoundException;
import io.github.hyuk.adsettlement.publisher.persistence.Publisher;
import io.github.hyuk.adsettlement.publisher.persistence.PublisherRepository;
import io.github.hyuk.adsettlement.publisher.persistence.enums.BlockedCategory;
import io.github.hyuk.adsettlement.publisher.persistence.enums.PublisherStatus;
import io.github.hyuk.adsettlement.publisher.persistence.enums.PublisherTopic;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.SortedSet;
import java.util.TreeSet;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class PublisherUpdater {
    private final PublisherRepository publisherRepository;

    public PublisherInfo updateStatus(Long publisherId, String status) {
        PublisherStatus publisherStatus;

        try {
            publisherStatus = PublisherStatus.valueOf(status);
        } catch (IllegalArgumentException exception) {
            throw new InvalidPublisherStatusException("잘못된 퍼블리셔 상태값입니다.");
        }

        Publisher publisher = publisherRepository.findById(publisherId)
                .orElseThrow(() -> new PublisherIdNotFoundException("존재하지 않는 퍼블리셔입니다."));


        publisher.updateStatus(publisherStatus);

        publisherRepository.flush();

        return PublisherMapper.toInfo(publisher);
    }

    public PublisherInfo updateTopics(Long publisherId, SortedSet<String> topics) {
        SortedSet<PublisherTopic> publisherTopics;

        try {
            publisherTopics = topics.stream()
                    .map(PublisherTopic::valueOf)
                    .collect(Collectors.toCollection(TreeSet::new));
        } catch (IllegalArgumentException exception) {
            throw new InvalidPublisherTopicException("잘못된 주제입니다.");
        }

        Publisher publisher = publisherRepository.findById(publisherId)
                .orElseThrow(() -> new PublisherIdNotFoundException("존재하지 않는 퍼블리셔입니다."));

        publisher.updateTopics(publisherTopics);

        publisherRepository.flush();

        return PublisherMapper.toInfo(publisher);
    }

    public PublisherInfo updateBlockedCategories(Long publisherId, SortedSet<String> blockedCategories) {
        SortedSet<BlockedCategory> categories;

        try {
            categories = blockedCategories.stream()
                    .map(BlockedCategory::valueOf)
                    .collect(Collectors.toCollection(TreeSet::new));
        } catch (IllegalArgumentException exception) {
            throw new InvalidBlockedCategoryException("잘못된 카테고리 값입니다.");
        }

        Publisher publisher = publisherRepository.findById(publisherId)
                .orElseThrow(() -> new PublisherIdNotFoundException("존재하지 않는 퍼블리셔입니다."));

        publisher.updateBlockedCategories(categories);

        publisherRepository.flush();

        return PublisherMapper.toInfo(publisher);
    }

    public PublisherInfo updateBlockedDomains(Long publisherId, SortedSet<String> blockedDomains) {
        Publisher publisher = publisherRepository.findById(publisherId)
                .orElseThrow(() -> new PublisherIdNotFoundException("존재하지 않는 퍼블리셔입니다."));

        publisher.updateBlockedDomains(blockedDomains);

        publisherRepository.flush();

        return PublisherMapper.toInfo(publisher);
    }
}
