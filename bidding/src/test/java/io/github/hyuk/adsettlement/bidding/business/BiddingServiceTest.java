package io.github.hyuk.adsettlement.bidding.business;

import io.github.hyuk.adsettlement.bidding.business.model.AdvertisementCandidate;
import io.github.hyuk.adsettlement.bidding.business.model.AdvertisementSelectionResult;
import io.github.hyuk.adsettlement.bidding.business.port.AdvertisementCandidatesQueryPort;
import io.github.hyuk.adsettlement.bidding.business.port.PublisherPlacementQueryPort;
import io.github.hyuk.adsettlement.bidding.implement.AdvertisementRanker;
import io.github.hyuk.adsettlement.bidding.business.model.AdvertisementRankingResult;
import io.github.hyuk.adsettlement.bidding.implement.AdSelectionAppender;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BiddingServiceTest {
    private static final String ORIGIN = "https://test.com";
    private static final UUID VISITOR_ID = UUID.randomUUID();

    @Mock
    private PublisherPlacementQueryPort publisherPlacementQueryPort;

    @Mock
    private AdvertisementCandidatesQueryPort advertisementCandidatesQueryPort;

    @Mock
    private AdvertisementRanker advertisementRanker;

    @Mock
    private AdSelectionAppender adSelectionAppender;

    @InjectMocks
    private BiddingService biddingService;

    @Test
    @DisplayName("광고 요청 시 지면 검증, 후보 조회, 랭킹 및 최종 후보 저장을 수행한다")
    void requestAdvertisementsSuccess() {
        // given
        List<AdvertisementCandidate> candidates =
                List.of(createCandidate(1L));

        AdvertisementCandidate selectedCandidate =
                createCandidate(1L);

        AdvertisementRankingResult rankingResult =
                new AdvertisementRankingResult(
                        selectedCandidate,
                        BigDecimal.valueOf(0.5),
                        BigDecimal.valueOf(105000)
                );

        UUID adSelectionId = UUID.randomUUID();

        when(advertisementCandidatesQueryPort.findCandidates())
                .thenReturn(candidates);

        when(advertisementRanker.rankSystem(candidates))
                .thenReturn(Optional.of(rankingResult));

        when(adSelectionAppender.append(rankingResult, 1L, 10L, VISITOR_ID))
                .thenReturn(adSelectionId);

        // when
        Optional<AdvertisementSelectionResult> result =
                biddingService.requestAdvertisements(1L, 10L, VISITOR_ID, ORIGIN);

        // then
        assertTrue(result.isPresent());
        assertEquals(adSelectionId, result.get().adSelectionId());
        assertEquals(selectedCandidate, result.get().candidate());

        InOrder inOrder = inOrder(
                publisherPlacementQueryPort,
                advertisementCandidatesQueryPort,
                advertisementRanker,
                adSelectionAppender
        );

        inOrder.verify(publisherPlacementQueryPort)
                .validateActivePlacement(1L, 10L, ORIGIN);

        inOrder.verify(advertisementCandidatesQueryPort)
                .findCandidates();

        inOrder.verify(advertisementRanker)
                .rankSystem(candidates);

        inOrder.verify(adSelectionAppender)
                .append(rankingResult, 1L, 10L, VISITOR_ID);
    }

    @Test
    @DisplayName("광고 지면 검증에 실패하면 후보 조회와 랭킹 및 저장을 수행하지 않는다")
    void requestAdvertisementsWithInvalidPlacement() {
        // given
        doThrow(new IllegalStateException("광고 지면 검증 실패"))
                .when(publisherPlacementQueryPort)
                .validateActivePlacement(1L, 10L, ORIGIN);

        // when & then
        assertThrows(
                IllegalStateException.class,
                () -> biddingService.requestAdvertisements(1L, 10L, VISITOR_ID, ORIGIN)
        );

        verifyNoInteractions(advertisementCandidatesQueryPort);
        verifyNoInteractions(advertisementRanker);
        verifyNoInteractions(adSelectionAppender);
    }

    @Test
    @DisplayName("광고 후보가 없으면 빈 결과를 반환하고 저장하지 않는다")
    void requestAdvertisementsWithEmptyCandidates() {
        // given
        List<AdvertisementCandidate> candidates = List.of();

        when(advertisementCandidatesQueryPort.findCandidates())
                .thenReturn(candidates);

        when(advertisementRanker.rankSystem(candidates))
                .thenReturn(Optional.empty());

        // when
        Optional<AdvertisementSelectionResult> result =
                biddingService.requestAdvertisements(1L, 10L, VISITOR_ID, ORIGIN);

        // then
        assertTrue(result.isEmpty());

        verify(publisherPlacementQueryPort)
                .validateActivePlacement(1L, 10L, ORIGIN);

        verify(advertisementCandidatesQueryPort)
                .findCandidates();

        verify(advertisementRanker)
                .rankSystem(candidates);

        verifyNoInteractions(adSelectionAppender);
    }

    @Test
    @DisplayName("visitorId가 없어도 광고를 선정하고, 선정 기록에는 null로 저장한다")
    void requestAdvertisementsWithoutVisitorId() {
        // given
        List<AdvertisementCandidate> candidates =
                List.of(createCandidate(1L));

        AdvertisementRankingResult rankingResult =
                new AdvertisementRankingResult(
                        createCandidate(1L),
                        BigDecimal.valueOf(0.5),
                        BigDecimal.valueOf(105000)
                );

        UUID adSelectionId = UUID.randomUUID();

        when(advertisementCandidatesQueryPort.findCandidates())
                .thenReturn(candidates);

        when(advertisementRanker.rankSystem(candidates))
                .thenReturn(Optional.of(rankingResult));

        when(adSelectionAppender.append(rankingResult, 1L, 10L, null))
                .thenReturn(adSelectionId);

        // when
        Optional<AdvertisementSelectionResult> result =
                biddingService.requestAdvertisements(1L, 10L, null, ORIGIN);

        // then
        assertTrue(result.isPresent());
        assertEquals(adSelectionId, result.get().adSelectionId());

        verify(adSelectionAppender).append(rankingResult, 1L, 10L, null);
    }

    private AdvertisementCandidate createCandidate(Long advertisementId) {
        return new AdvertisementCandidate(
                advertisementId,
                1L,
                "테스트 광고",
                BigDecimal.valueOf(100_000),
                BigDecimal.valueOf(100),
                BigDecimal.valueOf(10_000),
                "ACTIVE",
                "PURCHASE",
                Instant.parse("2026-11-30T00:00:00Z"),
                Instant.parse("2026-11-01T00:00:00Z"),
                Instant.parse("2026-12-31T23:59:59Z"),
                "https://shop.example.com/product/1"
        );
    }
}