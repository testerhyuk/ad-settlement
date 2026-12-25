package io.github.hyuk.adsettlement.bidding.business;

import io.github.hyuk.adsettlement.bidding.business.model.AdvertisementCandidate;
import io.github.hyuk.adsettlement.bidding.business.model.AdvertisementRankingResult;
import io.github.hyuk.adsettlement.bidding.business.model.AdvertisementSelectionResult;
import io.github.hyuk.adsettlement.bidding.business.model.AdvertisementSpend;
import io.github.hyuk.adsettlement.bidding.business.model.PublisherPlacementsQueryResponse;
import io.github.hyuk.adsettlement.bidding.business.port.AdvertisementCandidatesQueryPort;
import io.github.hyuk.adsettlement.bidding.business.port.AdvertisementSpendQueryPort;
import io.github.hyuk.adsettlement.bidding.business.port.HiddenAdvertiserQueryPort;
import io.github.hyuk.adsettlement.bidding.business.port.PublisherPlacementQueryPort;
import io.github.hyuk.adsettlement.bidding.business.properties.BiddingRequestProperties;
import io.github.hyuk.adsettlement.bidding.exception.PlacementCountExceededException;
import io.github.hyuk.adsettlement.bidding.implement.AdSelectionAppender;
import io.github.hyuk.adsettlement.bidding.implement.AdSelectionReader;
import io.github.hyuk.adsettlement.bidding.implement.AdvertisementRanker;
import io.github.hyuk.adsettlement.bidding.implement.BlockedDomainFilter;
import io.github.hyuk.adsettlement.bidding.implement.BudgetPacer;
import io.github.hyuk.adsettlement.bidding.implement.CreativeSelector;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.SortedSet;
import java.util.TreeSet;
import java.util.UUID;
import java.util.random.RandomGenerator;
import java.util.stream.LongStream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BiddingServiceTest {
    private static final String ORIGIN = "https://test.com";
    private static final String IMAGE_URL = "https://cdn.example.com/1.png";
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

    @Mock
    private RandomGenerator randomGenerator;

    private BiddingService biddingService;

    // 광고 ID와 광고주 ID를 서로 엇갈리게 두어, 둘을 바꿔 비교하면 실패하게 한다
    private final AdvertisementCandidate blockedDomain = createCandidate(10L, 40L, "https://shop.competitor.com");
    private final AdvertisementCandidate frequent = createCandidate(20L, 30L, "https://a.com");
    private final AdvertisementCandidate hidden = createCandidate(30L, 50L, "https://b.com");
    private final AdvertisementCandidate normal = createCandidate(50L, 20L, "https://c.com");

    // 도메인 필터와 소재 선택은 실제 객체를 쓴다. 난수는 따로 정하지 않으면 0이다
    @BeforeEach
    void setUp() {
        biddingService = new BiddingService(
                publisherPlacementQueryPort,
                advertisementCandidatesQueryPort,
                advertisementRanker,
                adSelectionAppender,
                new BlockedDomainFilter(),
                adSelectionReader,
                hiddenAdvertiserQueryPort,
                advertisementSpendQueryPort,
                budgetPacer,
                new CreativeSelector(randomGenerator),
                new BiddingRequestProperties(10)
        );
    }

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
        when(adSelectionAppender.append(rankingResult, 1L, 10L, VISITOR_ID, 1L)).thenReturn(adSelectionId);

        // when
        List<AdvertisementSelectionResult> result =
                biddingService.requestAdvertisements(1L, List.of(10L), VISITOR_ID, ORIGIN);

        // then
        assertEquals(List.of(new AdvertisementSelectionResult(10L, adSelectionId, IMAGE_URL)), result);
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
        when(adSelectionAppender.append(rankingResult, 1L, 10L, null, 1L)).thenReturn(adSelectionId);

        // when
        List<AdvertisementSelectionResult> result =
                biddingService.requestAdvertisements(1L, List.of(10L), null, ORIGIN);

        // then
        assertEquals(adSelectionId, result.getFirst().adSelectionId());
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
        when(adSelectionAppender.append(rankingResult, 1L, 10L, null, 1L)).thenReturn(adSelectionId);

        // when
        List<AdvertisementSelectionResult> result =
                biddingService.requestAdvertisements(1L, List.of(10L), null, ORIGIN);

        // then
        assertEquals(List.of(new AdvertisementSelectionResult(10L, adSelectionId, IMAGE_URL)), result);
    }

    @Test
    @DisplayName("쓴 돈 조회와 페이싱은 같은 시각을 기준으로 한다")
    void requestAdvertisementsWithSameTime() {
        // given
        givenCandidates(normal);
        givenPacing(List.of(normal), List.of(normal));
        when(advertisementRanker.rankSystem(List.of(normal), PUBLISHER_TOPICS)).thenReturn(Optional.empty());

        // when
        biddingService.requestAdvertisements(1L, List.of(10L), null, ORIGIN);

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
        assertTrue(biddingService.requestAdvertisements(1L, List.of(10L), null, ORIGIN).isEmpty());

        verifyNoInteractions(adSelectionAppender);
    }

    @Test
    @DisplayName("광고 지면 검증에 실패하면 후보 조회와 랭킹 및 저장을 수행하지 않는다")
    void requestAdvertisementsWithInvalidPlacement() {
        // given
        when(publisherPlacementQueryPort.validateActivePlacements(1L, List.of(10L), ORIGIN))
                .thenThrow(new IllegalStateException("광고 지면 검증 실패"));

        // when & then
        assertThrows(
                IllegalStateException.class,
                () -> biddingService.requestAdvertisements(1L, List.of(10L), VISITOR_ID, ORIGIN)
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
        assertTrue(biddingService.requestAdvertisements(1L, List.of(10L), VISITOR_ID, ORIGIN).isEmpty());

        verifyNoInteractions(advertisementSpendQueryPort, budgetPacer, adSelectionAppender);
    }

    @Test
    @DisplayName("지면 3개에 서로 다른 광고가 요청한 순서대로 뽑히고, 후보와 쓴 돈은 한 번만 조회한다")
    void requestAdvertisementsWithMultiplePlacements() {
        // given
        givenPlacements(
                List.of(12L, 10L, 11L),
                placement(12L, "LEADERBOARD"), placement(10L, "LEADERBOARD"), placement(11L, "LEADERBOARD")
        );
        givenCandidatesPassingPacing(List.of("LEADERBOARD"), frequent, hidden, normal);
        givenFirstCandidateWins();

        // when
        List<AdvertisementSelectionResult> results =
                biddingService.requestAdvertisements(1L, List.of(12L, 10L, 11L), null, ORIGIN);

        // then
        assertEquals(List.of(12L, 10L, 11L), placementIds(results));
        assertEquals(
                List.of(List.of(frequent, hidden, normal), List.of(hidden, normal), List.of(normal)),
                rankedCandidates(3)
        );
        verify(advertisementCandidatesQueryPort, times(1)).findCandidates(any(), any(), any());
        verify(advertisementSpendQueryPort, times(1)).getSpends(any(), any());
    }

    @Test
    @DisplayName("후보가 지면 수보다 적으면 뒤쪽 지면은 결과에 없다")
    void requestAdvertisementsWithFewerCandidates() {
        // given
        givenPlacements(
                List.of(10L, 11L, 12L),
                placement(10L, "LEADERBOARD"), placement(11L, "LEADERBOARD"), placement(12L, "LEADERBOARD")
        );
        givenCandidatesPassingPacing(List.of("LEADERBOARD"), frequent, hidden);
        givenFirstCandidateWins();

        // when
        List<AdvertisementSelectionResult> results =
                biddingService.requestAdvertisements(1L, List.of(10L, 11L, 12L), null, ORIGIN);

        // then
        assertEquals(List.of(10L, 11L), placementIds(results));
        verify(adSelectionAppender, times(2)).append(any(), any(), any(), any(), any());
    }

    @Test
    @DisplayName("지면마다 크기가 맞는 소재가 있는 광고만 뽑고, 그 크기의 소재를 저장하고 돌려준다")
    void requestAdvertisementsWithDifferentSizes() {
        // given
        AdvertisementCandidate both = createCandidate(60L, 1L, "https://d.com", List.of(
                new AdvertisementCandidate.CreativeInfo(1L, "BANNER", "LEADERBOARD", "https://cdn.example.com/wide.png"),
                new AdvertisementCandidate.CreativeInfo(2L, "BANNER", "MEDIUM_RECTANGLE", "https://cdn.example.com/box.png")
        ));

        givenPlacements(
                List.of(10L, 11L),
                placement(10L, "MEDIUM_RECTANGLE"), placement(11L, "LEADERBOARD")
        );
        givenCandidatesPassingPacing(List.of("MEDIUM_RECTANGLE", "LEADERBOARD"), normal, both);
        givenFirstCandidateWins();

        // when
        List<AdvertisementSelectionResult> results =
                biddingService.requestAdvertisements(1L, List.of(10L, 11L), null, ORIGIN);

        // then
        assertEquals(List.of(List.of(both), List.of(normal)), rankedCandidates(2));
        assertEquals(
                List.of("https://cdn.example.com/box.png", IMAGE_URL),
                results.stream().map(AdvertisementSelectionResult::imageUrl).toList()
        );
        verify(adSelectionAppender).append(any(), eq(1L), eq(10L), isNull(), eq(2L));
        verify(adSelectionAppender).append(any(), eq(1L), eq(11L), isNull(), eq(1L));
    }

    @Test
    @DisplayName("검증에서 빠진 지면은 비우고 나머지 지면은 채운다")
    void requestAdvertisementsWithUnusablePlacement() {
        // given
        givenPlacements(List.of(99L, 10L), placement(10L, "LEADERBOARD"));
        givenCandidatesPassingPacing(List.of("LEADERBOARD"), normal);
        givenFirstCandidateWins();

        // when & then
        assertEquals(
                List.of(10L),
                placementIds(biddingService.requestAdvertisements(1L, List.of(99L, 10L), null, ORIGIN))
        );
    }

    @Test
    @DisplayName("쓸 수 있는 지면이 하나도 없으면 후보를 조회하지 않고 빈 목록을 돌려준다")
    void requestAdvertisementsWithoutUsablePlacement() {
        // given
        givenPlacements(List.of(99L));

        // when & then
        assertTrue(biddingService.requestAdvertisements(1L, List.of(99L), null, ORIGIN).isEmpty());

        verifyNoInteractions(advertisementCandidatesQueryPort, adSelectionAppender);
    }

    @Test
    @DisplayName("같은 지면 번호를 두 번 보내면 한 번만 검증하고 광고도 하나만 뽑는다")
    void requestAdvertisementsWithDuplicatePlacement() {
        // given
        givenPlacements(List.of(10L), placement(10L, "LEADERBOARD"));
        givenCandidatesPassingPacing(List.of("LEADERBOARD"), frequent, normal);
        givenFirstCandidateWins();

        // when & then
        assertEquals(
                List.of(10L),
                placementIds(biddingService.requestAdvertisements(1L, List.of(10L, 10L), null, ORIGIN))
        );
    }

    @Test
    @DisplayName("지면이 최대 개수를 넘으면 최대 개수를 알려 주는 예외가 나고 지면을 검증하지 않는다")
    void requestAdvertisementsWithTooManyPlacements() {
        // given
        List<Long> placementIds = LongStream.rangeClosed(1, 11).boxed().toList();

        // when
        PlacementCountExceededException exception = assertThrows(
                PlacementCountExceededException.class,
                () -> biddingService.requestAdvertisements(1L, placementIds, null, ORIGIN)
        );

        // then
        assertTrue(exception.getMessage().contains("최대 10개"));
        verifyNoInteractions(publisherPlacementQueryPort);
    }

    @Test
    @DisplayName("지면이 최대 개수와 같으면 거절하지 않는다")
    void requestAdvertisementsWithMaxPlacements() {
        // given
        List<Long> placementIds = LongStream.rangeClosed(1, 10).boxed().toList();
        givenPlacements(placementIds);

        // when & then
        assertDoesNotThrow(() -> biddingService.requestAdvertisements(1L, placementIds, null, ORIGIN));
    }

    private void givenPlacements(List<Long> placementIds, PublisherPlacementsQueryResponse.Placement... usable) {
        when(publisherPlacementQueryPort.validateActivePlacements(1L, placementIds, ORIGIN))
                .thenReturn(createPlacements(usable));
    }

    private void givenCandidatesPassingPacing(List<String> sizes, AdvertisementCandidate... candidates) {
        when(advertisementCandidatesQueryPort.findCandidates(List.of("GAMBLING"), List.of("BANNER"), sizes))
                .thenReturn(List.of(candidates));
        givenPacing(List.of(candidates), List.of(candidates));
    }

    // 넘겨받은 후보 중 맨 앞의 광고가 1등이 된다. 후보가 없으면 1등도 없다
    private void givenFirstCandidateWins() {
        when(advertisementRanker.rankSystem(any(), eq(PUBLISHER_TOPICS))).thenAnswer(invocation -> {
            List<AdvertisementCandidate> candidates = invocation.getArgument(0);
            return candidates.stream().findFirst().map(this::createRankingResult);
        });
    }

    private List<List<AdvertisementCandidate>> rankedCandidates(int times) {
        ArgumentCaptor<List<AdvertisementCandidate>> captor = ArgumentCaptor.captor();
        verify(advertisementRanker, times(times)).rankSystem(captor.capture(), any());
        return captor.getAllValues();
    }

    private static List<Long> placementIds(List<AdvertisementSelectionResult> results) {
        return results.stream().map(AdvertisementSelectionResult::placementId).toList();
    }

    private static PublisherPlacementsQueryResponse.Placement placement(Long placementId, String size) {
        return new PublisherPlacementsQueryResponse.Placement(placementId, "BANNER", size);
    }

    private static PublisherPlacementsQueryResponse createPlacements(
            PublisherPlacementsQueryResponse.Placement... placements
    ) {
        return new PublisherPlacementsQueryResponse(
                PUBLISHER_TOPICS,
                new TreeSet<>(List.of("GAMBLING")),
                new TreeSet<>(List.of("competitor.com")),
                List.of(placements)
        );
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
        when(publisherPlacementQueryPort.validateActivePlacements(1L, List.of(10L), ORIGIN))
                .thenReturn(createPlacements(placement(10L, "LEADERBOARD")));

        when(advertisementCandidatesQueryPort.findCandidates(
                List.of("GAMBLING"), List.of("BANNER"), List.of("LEADERBOARD")
        )).thenReturn(List.of(candidates));
    }

    private AdvertisementRankingResult createRankingResult(AdvertisementCandidate candidate) {
        return new AdvertisementRankingResult(candidate, new BigDecimal("0.08"), BigDecimal.valueOf(1_800));
    }

    private static AdvertisementCandidate createCandidate(Long advertisementId, Long advertiserId, String landingUrl) {
        return createCandidate(advertisementId, advertiserId, landingUrl, List.of(
                new AdvertisementCandidate.CreativeInfo(1L, "BANNER", "LEADERBOARD", IMAGE_URL)
        ));
    }

    private static AdvertisementCandidate createCandidate(
            Long advertisementId,
            Long advertiserId,
            String landingUrl,
            List<AdvertisementCandidate.CreativeInfo> creatives
    ) {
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
                creatives
        );
    }
}
