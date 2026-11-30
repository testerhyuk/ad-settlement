package io.github.hyuk.adsettlement.publisher.business;

import io.github.hyuk.adsettlement.publisher.exception.AdPlacementPublisherMismatchException;
import io.github.hyuk.adsettlement.publisher.exception.InactiveAdPlacementException;
import io.github.hyuk.adsettlement.publisher.implement.AdPlacementReader;
import io.github.hyuk.adsettlement.publisher.implement.PublisherReader;
import io.github.hyuk.adsettlement.publisher.persistence.AdPlacement;
import io.github.hyuk.adsettlement.publisher.persistence.Publisher;
import io.github.hyuk.adsettlement.publisher.persistence.enums.PlacementStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PublisherPlacementQueryService {
    private final PublisherReader publisherReader;
    private final AdPlacementReader adPlacementReader;

    public void validateActivePlacement(Long publisherId, Long placementId) {
        // 1. 퍼블리셔 존재 여부 확인
        Publisher publisher = publisherReader.getById(publisherId);

        // 2. 광고 지면 존재 여부 확인
        AdPlacement adPlacement = adPlacementReader.getAdPlacement(placementId);

        // 3. 광고 지면과 퍼블리셔 소유 관계 확인
        if (!adPlacement.getPublisher().getPublisherId().equals(publisher.getPublisherId())) {
            throw new AdPlacementPublisherMismatchException("해당 퍼블리셔에 속하지 않는 광고 지면입니다");
        }

        // 4. 광고 지면 활성화 상태 확인
        if (adPlacement.getStatus() != PlacementStatus.ACTIVE) {
            throw new InactiveAdPlacementException("비활성화된 광고 지면입니다");
        }
    }
}
