package io.github.hyuk.adsettlement.publisher.business;

import io.github.hyuk.adsettlement.publisher.business.model.AdPlacementDetailResponseModel;
import io.github.hyuk.adsettlement.publisher.business.model.AdPlacementInfo;
import io.github.hyuk.adsettlement.publisher.business.model.AdPlacementResponseModel;
import io.github.hyuk.adsettlement.publisher.business.model.PublisherInfo;
import io.github.hyuk.adsettlement.publisher.implement.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class AdPlacementService {
    private final AdPlacementReader adPlacementReader;
    private final AdPlacementAppender adPlacementAppender;
    private final PublisherReader publisherReader;
    private final AdPlacementValidator adPlacementValidator;
    private final AdPlacementUpdater adPlacementUpdater;

    @Transactional
    public AdPlacementResponseModel register(String placementName, Long publisherId, String size) {
        adPlacementValidator.validateSize(size);

        PublisherInfo publisherInfo = publisherReader.getById(publisherId);

        adPlacementReader.validateNotExists(publisherInfo.publisherId(), placementName);

        AdPlacementInfo savedAdPlacementInfo = adPlacementAppender.append(publisherInfo, placementName, size);

        log.info("광고 지면 등록. placementId={}, publisherId={}, size={}",
                savedAdPlacementInfo.placementId(), savedAdPlacementInfo.publisherId(), savedAdPlacementInfo.size());

        return AdPlacementResponseModel.from(savedAdPlacementInfo);
    }

    @Transactional(readOnly = true)
    public AdPlacementDetailResponseModel getAdPlacement(Long adPlacementId, Long publisherId) {
        AdPlacementInfo adPlacementInfo = adPlacementReader.getAdPlacement(adPlacementId);

        adPlacementValidator.validateOwnedBy(adPlacementInfo, publisherId);

        PublisherInfo publisherInfo = publisherReader.getById(adPlacementInfo.publisherId());

        return AdPlacementDetailResponseModel.from(adPlacementInfo, publisherInfo);
    }

    @Transactional
    public AdPlacementResponseModel updateStatus(Long adPlacementId, String status) {
        AdPlacementInfo updated = adPlacementUpdater.updateStatus(adPlacementId, status);

        log.info("광고 지면 상태 변경. placementId={}, status={}",
                updated.placementId(), updated.status());

        return AdPlacementResponseModel.from(updated);
    }
}
