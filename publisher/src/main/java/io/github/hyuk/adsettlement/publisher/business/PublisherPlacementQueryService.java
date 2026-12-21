package io.github.hyuk.adsettlement.publisher.business;

import io.github.hyuk.adsettlement.publisher.business.model.AdPlacementInfo;
import io.github.hyuk.adsettlement.publisher.business.model.PublisherInfo;
import io.github.hyuk.adsettlement.publisher.business.model.PublisherPlacementResponse;
import io.github.hyuk.adsettlement.publisher.business.model.PublisherPlacementsResponse;
import io.github.hyuk.adsettlement.publisher.implement.AdPlacementReader;
import io.github.hyuk.adsettlement.publisher.implement.AdPlacementValidator;
import io.github.hyuk.adsettlement.publisher.implement.PublisherReader;
import io.github.hyuk.adsettlement.publisher.implement.PublisherValidator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PublisherPlacementQueryService {
    private final PublisherReader publisherReader;
    private final AdPlacementReader adPlacementReader;
    private final AdPlacementValidator adPlacementValidator;
    private final PublisherValidator publisherValidator;

    public PublisherPlacementResponse validateActivePlacement(Long publisherId, Long placementId, String origin) {
        // 1. 퍼블리셔 존재 여부 확인
        PublisherInfo publisher = publisherReader.getById(publisherId);

        // 2. 퍼블리셔가 VERIFIED 상태인지 확인
        publisherValidator.validateVerified(publisher);

        // 3. 퍼블리셔 출처 검증
        publisherValidator.validateOrigin(publisher, origin);

        // 4. 광고 지면 존재 여부 확인
        AdPlacementInfo adPlacement = adPlacementReader.getAdPlacement(placementId);

        // 5. 광고 지면과 퍼블리셔 소유 관계 확인
        adPlacementValidator.validateOwnedBy(adPlacement, publisher.publisherId());

        // 6. 광고 지면 활성화 상태 확인
        adPlacementValidator.validateActive(adPlacement);

        return PublisherPlacementResponse.from(publisher, adPlacement);
    }

    // 퍼블리셔에 문제가 있으면 전체를 거절하고, 지면에 문제가 있으면 그 지면만 뺀다
    public PublisherPlacementsResponse validateActivePlacements(
            Long publisherId,
            List<Long> placementIds,
            String origin
    ) {
        // 1. 퍼블리셔 존재 여부 확인
        PublisherInfo publisher = publisherReader.getById(publisherId);

        // 2. 퍼블리셔가 VERIFIED 상태인지 확인
        publisherValidator.validateVerified(publisher);

        // 3. 퍼블리셔 출처 검증
        publisherValidator.validateOrigin(publisher, origin);

        // 4. 지면을 한 번에 조회해서 이 퍼블리셔의 활성 지면만 남긴다
        List<AdPlacementInfo> usablePlacements = adPlacementReader.getAdPlacements(placementIds).stream()
                .filter(adPlacement -> adPlacementValidator.isUsable(adPlacement, publisher.publisherId()))
                .toList();

        logExcludedPlacements(publisherId, placementIds, usablePlacements);

        return PublisherPlacementsResponse.from(publisher, usablePlacements);
    }

    // 퍼블리셔가 광고가 비는 이유를 물어볼 때 찾기 위해 남긴다
    private void logExcludedPlacements(
            Long publisherId,
            List<Long> placementIds,
            List<AdPlacementInfo> usablePlacements
    ) {
        List<Long> usablePlacementIds = usablePlacements.stream()
                .map(AdPlacementInfo::placementId)
                .toList();

        List<Long> excludedPlacementIds = placementIds.stream()
                .filter(placementId -> !usablePlacementIds.contains(placementId))
                .toList();

        if (!excludedPlacementIds.isEmpty()) {
            log.warn("unusable ad placements excluded. publisherId={}, placementIds={}",
                    publisherId, excludedPlacementIds);
        }
    }
}
