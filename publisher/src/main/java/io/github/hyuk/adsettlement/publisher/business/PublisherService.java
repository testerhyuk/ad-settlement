package io.github.hyuk.adsettlement.publisher.business;

import io.github.hyuk.adsettlement.publisher.business.model.AdPlacementInfo;
import io.github.hyuk.adsettlement.publisher.business.model.PublisherDetailResponseModel;
import io.github.hyuk.adsettlement.publisher.business.model.PublisherInfo;
import io.github.hyuk.adsettlement.publisher.business.model.PublisherResponseModel;
import io.github.hyuk.adsettlement.publisher.implement.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.SortedSet;

@Slf4j
@Service
@RequiredArgsConstructor
public class PublisherService {
    private final PublisherReader publisherReader;
    private final PublisherAppender publisherAppender;
    private final AdPlacementReader adPlacementReader;
    private final PublisherUpdater publisherUpdater;
    private final DomainNormalizer domainNormalizer;
    private final PublisherValidator publisherValidator;

    @Transactional
    public PublisherResponseModel register(
            String publisherName,
            String siteUrl,
            SortedSet<String> topics,
            SortedSet<String> blockedCategories,
            SortedSet<String> blockedDomains
    ) {
        publisherValidator.validateTopics(topics);

        publisherValidator.validateBlockedCategories(blockedCategories);

        SortedSet<String> normalizedBlockedDomains = domainNormalizer.normalizeBlockedDomains(blockedDomains);

        publisherValidator.validateBlockedDomains(normalizedBlockedDomains);

        publisherReader.validateNotExists(siteUrl);


        PublisherInfo publisherInfo = publisherAppender.append(
                publisherName,
                siteUrl,
                topics,
                blockedCategories,
                normalizedBlockedDomains
        );

        log.info("publisher registered. publisherId={}, siteUrl={}, status={}",
                publisherInfo.publisherId(), publisherInfo.siteUrl(), publisherInfo.status());

        return PublisherResponseModel.from(publisherInfo);
    }

    // 퍼블리셔 조회
    @Transactional(readOnly = true)
    public PublisherResponseModel getPublisher(Long publisherId) {
        PublisherInfo publisherInfo = publisherReader.getById(publisherId);

        return PublisherResponseModel.from(publisherInfo);
    }

    // 퍼블리셔를 조회하면서 모든 배너 위치 포함 조회
    @Transactional(readOnly = true)
    public PublisherDetailResponseModel getPublisherWithAdPlacementList(Long publisherId) {
        PublisherInfo publisherInfo = publisherReader.getById(publisherId);

        List<AdPlacementInfo> adPlacementInfoList = adPlacementReader.getAdPlacementList(publisherInfo.publisherId());

        return PublisherDetailResponseModel.from(publisherInfo, adPlacementInfoList);
    }

    @Transactional
    public PublisherResponseModel updateStatus(Long publisherId, String status) {
        PublisherInfo publisherInfo = publisherUpdater.updateStatus(publisherId, status);

        log.info("publisher status changed. publisherId={}, status={}",
                publisherInfo.publisherId(), publisherInfo.status());

        return PublisherResponseModel.from(publisherInfo);
    }

    @Transactional
    public PublisherResponseModel updateTopics(Long publisherId, SortedSet<String> topics) {
        publisherValidator.validateTopics(topics);

        PublisherInfo publisherInfo = publisherUpdater.updateTopics(publisherId, topics);

        log.info("publisher topics changed. publisherId={}, topics={}",
                publisherInfo.publisherId(), publisherInfo.topics());

        return PublisherResponseModel.from(publisherInfo);
    }

    @Transactional
    public PublisherResponseModel updateBlockedCategories(Long publisherId, SortedSet<String> blockedCategories) {
        PublisherInfo publisherInfo = publisherUpdater.updateBlockedCategories(publisherId, blockedCategories);

        log.info("publisher blocked categories changed. publisherId={}, blockedCategories={}",
                publisherInfo.publisherId(), publisherInfo.blockedCategories());

        return PublisherResponseModel.from(publisherInfo);
    }

    @Transactional
    public PublisherResponseModel updateBlockedDomains(Long publisherId, SortedSet<String> blockedDomains) {
        SortedSet<String> normalizedBlockedDomains = domainNormalizer.normalizeBlockedDomains(blockedDomains);

        publisherValidator.validateBlockedDomains(normalizedBlockedDomains);

        PublisherInfo publisherInfo = publisherUpdater.updateBlockedDomains(publisherId, normalizedBlockedDomains);

        log.info("publisher blocked domains changed. publisherId={}, blockedDomainCount={}",
                publisherInfo.publisherId(), publisherInfo.blockedDomains().size());

        return PublisherResponseModel.from(publisherInfo);
    }
}
