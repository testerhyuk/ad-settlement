package io.github.hyuk.adsettlement.bidding.business;

import io.github.hyuk.adsettlement.bidding.business.model.*;
import io.github.hyuk.adsettlement.bidding.business.port.AdvertisementCandidatesQueryPort;
import io.github.hyuk.adsettlement.bidding.business.port.AdvertisementSpendQueryPort;
import io.github.hyuk.adsettlement.bidding.business.port.HiddenAdvertiserQueryPort;
import io.github.hyuk.adsettlement.bidding.business.port.PublisherPlacementQueryPort;
import io.github.hyuk.adsettlement.bidding.business.properties.BiddingRequestProperties;
import io.github.hyuk.adsettlement.bidding.exception.PlacementCountExceededException;
import io.github.hyuk.adsettlement.bidding.implement.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class BiddingService {
    private final PublisherPlacementQueryPort publisherPlacementQueryPort;
    private final AdvertisementCandidatesQueryPort advertisementCandidatesQueryPort;
    private final AdvertisementRanker advertisementRanker;
    private final AdSelectionAppender adSelectionAppender;
    private final BlockedDomainFilter blockedDomainFilter;
    private final AdSelectionReader adSelectionReader;
    private final HiddenAdvertiserQueryPort hiddenAdvertiserQueryPort;
    private final AdvertisementSpendQueryPort advertisementSpendQueryPort;
    private final BudgetPacer budgetPacer;
    private final CreativeSelector creativeSelector;
    private final BiddingRequestProperties biddingRequestProperties;

    /**
     * 한 화면의 지면들에 서로 다른 광고를 하나씩 뽑는다
     * - 결과는 요청한 지면 순서대로 담는다. 광고를 못 채운 지면은 결과에 없다
     * - 후보 조회와 걸러내기는 지면 수와 상관없이 한 번만 하고, 순위부터 지면마다 정한다
     */
    public List<AdvertisementSelectionResult> requestAdvertisements(
            Long publisherId,
            List<Long> placementIds,
            UUID visitorId,
            String origin
    ) {
        validatePlacementCount(placementIds);

        Instant now = Instant.now();

        // 1. 퍼블리셔 및 광고 지면 검증. 같은 지면 번호는 하나만 남기고, 쓸 수 있는 지면만 돌아온다
        PublisherPlacementsQueryResponse queryResponse = publisherPlacementQueryPort.validateActivePlacements(
                publisherId,
                placementIds.stream().distinct().toList(),
                origin
        );
        List<PublisherPlacementsQueryResponse.Placement> placements = queryResponse.placements();

        if (placements.isEmpty()) return List.of();

        // 2. 광고 후보 조회. 모든 지면의 형식과 크기로 한 번에 찾는다
        List<AdvertisementCandidate> candidates =
                advertisementCandidatesQueryPort.findCandidates(
                    List.copyOf(queryResponse.blockedCategories()),
                    placements.stream().map(PublisherPlacementsQueryResponse.Placement::format).distinct().toList(),
                    placements.stream().map(PublisherPlacementsQueryResponse.Placement::size).distinct().toList()
                );

        // 3. 차단 도메인 제외
        List<AdvertisementCandidate> remaining = blockedDomainFilter.filteringBlockedDomain(
                candidates,
                queryResponse.blockedDomains()
        );

        log.debug("원본 광고 후보 개수 : {}, 차단 도메인이 제거된 광고 후보 개수 : {}",
                candidates.size(),
                remaining.size()
        );

        if (visitorId != null) {
            // 4. 최대 횟수만큼 뽑힌 광고 제외
            List<Long> excludedAdvertisementIds = adSelectionReader.findExcludedAdvertisementIds(
                    visitorId,
                    now
            );

            remaining = remaining.stream()
                    .filter(candidate -> !excludedAdvertisementIds.contains(
                            candidate.advertisementId()
                    ))
                    .toList();

            log.debug("최대 횟수로 뽑힌 광고 제외 후 후보 개수 : {}", remaining.size());

            // 5. 방문자가 숨긴 광고주의 광고 제외
            List<Long> hiddenAdvertiserIds = hiddenAdvertiserQueryPort.getHiddenAdvertiserIds(visitorId);

            remaining = remaining.stream()
                    .filter(candidate -> !hiddenAdvertiserIds.contains(candidate.advertiserId()))
                    .toList();

            log.debug("방문자가 숨긴 광고 제외 후 후보 개수 : {}", remaining.size());
        }

        // 6. 예산 페이싱
        if (!remaining.isEmpty()) {
            List<Long> advertisementIds = remaining.stream()
                    .map(AdvertisementCandidate::advertisementId)
                    .toList();

            Map<Long, AdvertisementSpend> spends = advertisementSpendQueryPort.getSpends(
                    advertisementIds,
                    now
            );

            remaining = budgetPacer.filter(remaining, spends, now);
        }

        // 7. 지면마다 광고 선정
        List<AdvertisementSelectionResult> results = new ArrayList<>();

        for (PublisherPlacementsQueryResponse.Placement placement : placements) {
            // 7-1. 이 지면에 맞는 소재가 있는 후보 중 1등 선정
            Optional<AdvertisementRankingResult> rankingResult = advertisementRanker.rankSystem(
                    findMatchedCandidates(remaining, placement),
                    queryResponse.topics()
            );

            // 뽑을 광고가 없으면 이 지면은 비운다
            if (rankingResult.isEmpty()) continue;

            AdvertisementRankingResult winner = rankingResult.get();

            // 7-2. 1등 광고의 소재 중 이 지면에 나갈 소재 선택
            AdvertisementCandidate.CreativeInfo creative = creativeSelector.select(
                    winner.candidate().creatives(),
                    placement.format(),
                    placement.size()
            );

            // 7-3. 선정 기록 저장
            UUID adSelectionId = adSelectionAppender.append(
                    winner,
                    publisherId,
                    placement.placementId(),
                    visitorId,
                    creative.creativeId()
            );

            results.add(new AdvertisementSelectionResult(
                    placement.placementId(),
                    adSelectionId,
                    creative.imageUrl()
            ));

            // 7-4. 같은 화면에 같은 광고가 두 번 나오지 않도록 뽑힌 광고를 다음 지면의 후보에서 제외
            remaining = remaining.stream()
                    .filter(candidate -> !candidate.advertisementId().equals(winner.candidate().advertisementId()))
                    .toList();
        }

        log.debug("쓸 수 있는 지면 수 : {}, 광고를 못 채운 지면 수 : {}",
                placements.size(),
                placements.size() - results.size()
        );

        return results;
    }

    // 넘친 지면만 잘라내면 퍼블리셔가 왜 비는지 알 수 없으므로 요청 전체를 거절한다
    private void validatePlacementCount(List<Long> placementIds) {
        int maxPlacements = biddingRequestProperties.maxPlacements();

        if (placementIds.size() > maxPlacements) {
            throw new PlacementCountExceededException(
                    "한 번에 요청할 수 있는 광고 지면은 최대 " + maxPlacements + "개입니다."
                            + " 요청한 지면 수: " + placementIds.size()
            );
        }
    }

    // 지면의 형식과 크기가 모두 맞는 소재가 하나라도 있는 후보만 남긴다
    private List<AdvertisementCandidate> findMatchedCandidates(
            List<AdvertisementCandidate> candidates,
            PublisherPlacementsQueryResponse.Placement placement
    ) {
        return candidates.stream()
                .filter(candidate -> candidate.creatives().stream()
                        .anyMatch(creative -> creative.format().equals(placement.format())
                                && creative.size().equals(placement.size())))
                .toList();
    }
}
