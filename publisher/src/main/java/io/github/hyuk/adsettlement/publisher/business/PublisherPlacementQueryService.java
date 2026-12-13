package io.github.hyuk.adsettlement.publisher.business;

import io.github.hyuk.adsettlement.publisher.business.model.AdPlacementInfo;
import io.github.hyuk.adsettlement.publisher.business.model.PublisherInfo;
import io.github.hyuk.adsettlement.publisher.business.model.PublisherPlacementResponse;
import io.github.hyuk.adsettlement.publisher.implement.AdPlacementReader;
import io.github.hyuk.adsettlement.publisher.implement.AdPlacementValidator;
import io.github.hyuk.adsettlement.publisher.implement.PublisherReader;
import io.github.hyuk.adsettlement.publisher.implement.PublisherValidator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
}
