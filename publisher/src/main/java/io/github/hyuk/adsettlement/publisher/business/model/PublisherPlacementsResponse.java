package io.github.hyuk.adsettlement.publisher.business.model;

import java.util.List;
import java.util.SortedSet;

/**
 * 여러 지면 검증 결과
 * - placements에는 광고를 넣을 수 있는 지면만 요청한 순서대로 담는다. 하나도 없으면 빈 목록이다
 */
public record PublisherPlacementsResponse(
        SortedSet<String> topics,
        SortedSet<String> blockedCategories,
        SortedSet<String> blockedDomains,
        List<Placement> placements
) {
    public record Placement(
            Long placementId,
            String format,
            String size
    ) {
    }

    public static PublisherPlacementsResponse from(
            PublisherInfo publisherInfo,
            List<AdPlacementInfo> adPlacementInfoList
    ) {
        return new PublisherPlacementsResponse(
                publisherInfo.topics(),
                publisherInfo.blockedCategories(),
                publisherInfo.blockedDomains(),
                adPlacementInfoList.stream()
                        .map(adPlacementInfo -> new Placement(
                                adPlacementInfo.placementId(),
                                adPlacementInfo.format(),
                                adPlacementInfo.size()
                        ))
                        .toList()
        );
    }
}
