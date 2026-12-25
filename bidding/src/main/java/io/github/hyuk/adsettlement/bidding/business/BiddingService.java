package io.github.hyuk.adsettlement.bidding.business;

import io.github.hyuk.adsettlement.bidding.business.model.*;
import io.github.hyuk.adsettlement.bidding.business.port.AdvertisementCandidatesQueryPort;
import io.github.hyuk.adsettlement.bidding.business.port.AdvertisementSpendQueryPort;
import io.github.hyuk.adsettlement.bidding.business.port.HiddenAdvertiserQueryPort;
import io.github.hyuk.adsettlement.bidding.business.port.PublisherPlacementQueryPort;
import io.github.hyuk.adsettlement.bidding.implement.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Instant;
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

    public Optional<AdvertisementSelectionResult> requestAdvertisements(
            Long publisherId,
            Long placementId,
            UUID visitorId,
            String origin
    ) {
        Instant now = Instant.now();

        // 1. 퍼블리셔 및 광고 지면 검증
        PublisherPlacementQueryResponse queryResponse = publisherPlacementQueryPort.validateActivePlacement(
                publisherId,
                placementId,
                origin
        );

        // 2. 광고 후보 조회
        List<AdvertisementCandidate> candidates =
                advertisementCandidatesQueryPort.findCandidates(
                    List.copyOf(queryResponse.blockedCategories()),
                    List.of(queryResponse.format()),
                    List.of(queryResponse.size())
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

        // 7. 광고 랭킹 산정 및 최종 후보 선정
        Optional<AdvertisementRankingResult> rankingResult = advertisementRanker.rankSystem(
                remaining,
                queryResponse.topics()
        );

        // 8. 최종 후보 저장
        return rankingResult.map(result -> {
            var adSelectionId = adSelectionAppender.append(
                    result,
                    publisherId,
                    placementId,
                    visitorId
            );

            return new AdvertisementSelectionResult(
                    adSelectionId,
                    result.candidate()
            );
        });
    }
}