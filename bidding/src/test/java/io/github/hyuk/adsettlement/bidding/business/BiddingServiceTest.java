package io.github.hyuk.adsettlement.bidding.business;

import io.github.hyuk.adsettlement.bidding.business.model.AdvertisementCandidate;
import io.github.hyuk.adsettlement.bidding.business.model.AdvertisementRankingResult;
import io.github.hyuk.adsettlement.bidding.business.model.AdvertisementSelectionResult;
import io.github.hyuk.adsettlement.bidding.business.model.AdvertisementSpend;
import io.github.hyuk.adsettlement.bidding.business.model.PublisherPlacementQueryResponse;
import io.github.hyuk.adsettlement.bidding.business.port.AdvertisementCandidatesQueryPort;
import io.github.hyuk.adsettlement.bidding.business.port.AdvertisementSpendQueryPort;
import io.github.hyuk.adsettlement.bidding.business.port.HiddenAdvertiserQueryPort;
import io.github.hyuk.adsettlement.bidding.business.port.PublisherPlacementQueryPort;
import io.github.hyuk.adsettlement.bidding.implement.AdSelectionAppender;
import io.github.hyuk.adsettlement.bidding.implement.AdSelectionReader;
import io.github.hyuk.adsettlement.bidding.implement.AdvertisementRanker;
import io.github.hyuk.adsettlement.bidding.implement.BlockedDomainFilter;
import io.github.hyuk.adsettlement.bidding.implement.BudgetPacer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.SortedSet;
import java.util.TreeSet;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BiddingServiceTest {
    private static final String ORIGIN = "https://test.com";
    private static final UUID VISITOR_ID = UUID.randomUUID();
    private static final SortedSet<String> PUBLISHER_TOPICS = new TreeSet<>(List.of("SPORTS"));

    @Mock
    private PublisherPlacementQueryPort publisherPlacementQueryPort;

    @Mock
    private AdvertisementCandidatesQueryPort advertisementCandidatesQueryPort;

    @Mock
    private AdvertisementRanker advertisementRanker;

    @Mock
    private AdSelectionAppender adSelectionAppender;

    @Mock
    private AdSelectionReader adSelectionReader;

    @Mock
    private HiddenAdvertiserQueryPort hiddenAdvertiserQueryPort;

    @Mock
    private AdvertisementSpendQueryPort advertisementSpendQueryPort;

    @Mock
    private BudgetPacer budgetPacer;

    // 외부 의존이 없어 실제 객체를 쓴다
    @Spy
    private BlockedDomainFilter blockedDomainFilter = new BlockedDomainFilter();

    @InjectMocks
    private BiddingService biddingService;

    // 광고 ID와 광고주 ID를 서로 엇갈리게 두어, 둘을 바꿔 비교하면 실패하게 한다
    private final AdvertisementCandidate blockedDomain = createCandidate(10L, 40L, "https://shop.competitor.com");
    private final AdvertisementCandidate frequent = createCandidate(20L, 30L, "https://a.com");
    private final AdvertisementCandidate hidden = createCandidate(30L, 50L, "https://b.com");
    private final AdvertisementCandidate normal = createCandidate(50L, 20L, "https://c.com");

    @Test
    @DisplayName("차단 도메인, 빈도 제한, 숨긴 광고주를 뺀 후보만 페이싱과 순위로 넘기고 1등을 저장한다")
    void requestAdvertisementsSuccess() {
        // given
        givenCandidates(blockedDomain, frequent, hidden, normal);
        when(adSelectionReader.findExcludedAdvertisementIds(eq(VISITOR_ID), any(Instant.class)))
                .thenReturn(List.of(20L));
        when(hiddenAdvertiserQueryPort.getHiddenAdvertiserIds(VISITOR_ID)).thenReturn(List.of(50L));
        givenPacing(List.of(normal), List.of(normal));

        AdvertisementRankingResult rankingResult = createRankingResult(normal);
        UUID adSelectionId = UUID.randomUUID();

        when(advertisementRanker.rankSystem(List.of(normal), PUBLISHER_TOPICS))
                .thenReturn(Optional.of(rankingResult));
        when(adSelectionAppender.append(rankingResult, 1L, 10L, VISITOR_ID)).thenReturn(adSelectionId);

        // when
        Optional<AdvertisementSelectionResult> result =
                biddingService.requestAdvertisements(1L, 10L, VISITOR_ID, ORIGIN);

        // then
        assertEquals(Optional.of(new AdvertisementSelectionResult(adSelectionId, normal)), result);
    }

    @Test
    @DisplayName("visitorId가 없으면 빈도 제한과 그만 보기만 건너뛰고, 차단 도메인은 그대로 뺀다")
    void requestAdvertisementsWithoutVisitorId() {
        // given
        givenCandidates(blockedDomain, frequent, hidden, normal);
        givenPacing(List.of(frequent, hidden, normal), List.of(frequent, hidden, normal));

        AdvertisementRankingResult rankingResult = createRankingResult(frequent);
        UUID adSelectionId = UUID.randomUUID();

        when(advertisementRanker.rankSystem(List.of(frequent, hidden, normal), PUBLISHER_TOPICS))
                .thenReturn(Optional.of(rankingResult));
        when(adSelectionAppender.append(rankingResult, 1L, 10L, null)).thenReturn(adSelectionId);

        // when
        Optional<AdvertisementSelectionResult> result =
                biddingService.requestAdvertisements(1L, 10L, null, ORIGIN);

        // then
        assertEquals(adSelectionId, result.orElseThrow().adSelectionId());
        verifyNoInteractions(adSelectionReader, hiddenAdvertiserQueryPort);
    }

    @Test
    @DisplayName("페이싱을 통과한 후보만 순위로 넘긴다")
    void requestAdvertisementsWithPacing() {
        // given
        givenCandidates(frequent, hidden, normal);
        givenPacing(List.of(frequent, hidden, normal), List.of(hidden));

        AdvertisementRankingResult rankingResult = createRankingResult(hidden);
        UUID adSelectionId = UUID.randomUUID();

        when(advertisementRanker.rankSystem(List.of(hidden), PUBLISHER_TOPICS))
                .thenReturn(Optional.of(rankingResult));
        when(adSelectionAppender.append(rankingResult, 1L, 10L, null)).thenReturn(adSelectionId);

        // when
        Optional<AdvertisementSelectionResult> result =
                biddingService.requestAdvertisements(1L, 10L, null, ORIGIN);

        // then
        assertEquals(Optional.of(new AdvertisementSelectionResult(adSelectionId, hidden)), result);
    }

    @Test
    @DisplayName("쓴 돈 조회와 페이싱은 같은 시각을 기준으로 한다")
    void requestAdvertisementsWithSameTime() {
        // given
        givenCandidates(normal);
        givenPacing(List.of(normal), List.of(normal));
        when(advertisementRanker.rankSystem(List.of(normal), PUBLISHER_TOPICS)).thenReturn(Optional.empty());

        // when
        biddingService.requestAdvertisements(1L, 10L, null, ORIGIN);

        // then
        ArgumentCaptor<Instant> spendTime = ArgumentCaptor.forClass(Instant.class);
        ArgumentCaptor<Instant> pacingTime = ArgumentCaptor.forClass(Instant.class);
        verify(advertisementSpendQueryPort).getSpends(any(), spendTime.capture());
        verify(budgetPacer).filter(any(), any(), pacingTime.capture());

        assertEquals(spendTime.getValue(), pacingTime.getValue());
    }

    @Test
    @DisplayName("페이싱으로 후보가 모두 빠지면 빈 결과를 반환하고 저장하지 않는다")
    void requestAdvertisementsWithAllPaced() {
        // given
        givenCandidates(normal);
        givenPacing(List.of(normal), List.of());
        when(advertisementRanker.rankSystem(List.of(), PUBLISHER_TOPICS)).thenReturn(Optional.empty());

        // when & then
        assertTrue(biddingService.requestAdvertisements(1L, 10L, null, ORIGIN).isEmpty());

        verifyNoInteractions(adSelectionAppender);
    }

    @Test
    @DisplayName("광고 지면 검증에 실패하면 후보 조회와 랭킹 및 저장을 수행하지 않는다")
    void requestAdvertisementsWithInvalidPlacement() {
        // given
        when(publisherPlacementQueryPort.validateActivePlacement(1L, 10L, ORIGIN))
                .thenThrow(new IllegalStateException("광고 지면 검증 실패"));

        // when & then
        assertThrows(
                IllegalStateException.class,
                () -> biddingService.requestAdvertisements(1L, 10L, VISITOR_ID, ORIGIN)
        );

        verifyNoInteractions(advertisementCandidatesQueryPort, advertisementRanker, adSelectionAppender);
    }

    @Test
    @DisplayName("광고 후보가 없으면 쓴 돈을 조회하지 않고, 빈 결과를 반환하며 저장하지 않는다")
    void requestAdvertisementsWithEmptyCandidates() {
        // given
        givenCandidates();
        when(advertisementRanker.rankSystem(List.of(), PUBLISHER_TOPICS)).thenReturn(Optional.empty());

        // when & then
        assertTrue(biddingService.requestAdvertisements(1L, 10L, VISITOR_ID, ORIGIN).isEmpty());

        verifyNoInteractions(advertisementSpendQueryPort, budgetPacer, adSelectionAppender);
    }

    // before의 쓴 돈을 조회해 페이싱에 넘기면 after만 남는다
    private void givenPacing(List<AdvertisementCandidate> before, List<AdvertisementCandidate> after) {
        List<Long> advertisementIds = before.stream().map(AdvertisementCandidate::advertisementId).toList();
        Map<Long, AdvertisementSpend> spends = Map.of(
                before.getFirst().advertisementId(),
                new AdvertisementSpend(BigDecimal.ONE, BigDecimal.TEN)
        );

        when(advertisementSpendQueryPort.getSpends(eq(advertisementIds), any(Instant.class))).thenReturn(spends);
        when(budgetPacer.filter(eq(before), eq(spends), any(Instant.class))).thenReturn(after);
    }

    // 지면의 차단 카테고리, 형식, 크기가 후보 조회에 그대로 넘어가야 candidates가 나온다
    private void givenCandidates(AdvertisementCandidate... candidates) {
        when(publisherPlacementQueryPort.validateActivePlacement(1L, 10L, ORIGIN))
                .thenReturn(new PublisherPlacementQueryResponse(
                        10L,
                        "BANNER",
                        "LEADERBOARD",
                        new TreeSet<>(List.of("GAMBLING")),
                        new TreeSet<>(List.of("competitor.com")),
                        PUBLISHER_TOPICS
                ));

        when(advertisementCandidatesQueryPort.findCandidates(
                List.of("GAMBLING"), List.of("BANNER"), List.of("LEADERBOARD")
        )).thenReturn(List.of(candidates));
    }

    private AdvertisementRankingResult createRankingResult(AdvertisementCandidate candidate) {
        return new AdvertisementRankingResult(candidate, new BigDecimal("0.08"), BigDecimal.valueOf(1_800));
    }

    private static AdvertisementCandidate createCandidate(Long advertisementId, Long advertiserId, String landingUrl) {
        return new AdvertisementCandidate(
                advertisementId,
                advertiserId,
                "테스트 광고",
                BigDecimal.valueOf(100_000),
                BigDecimal.valueOf(1_000),
                BigDecimal.valueOf(10_000),
                "ACTIVE",
                "SIGN_UP",
                Instant.parse("2026-11-30T00:00:00Z"),
                Instant.parse("2026-11-01T00:00:00Z"),
                Instant.parse("2026-12-31T23:59:59Z"),
                landingUrl,
                new TreeSet<>(List.of("GENERAL")),
                BigDecimal.valueOf(50_000),
                List.of(new AdvertisementCandidate.CreativeInfo(1L, "LEADERBOARD", "https://cdn.example.com/1.png"))
        );
    }
}
