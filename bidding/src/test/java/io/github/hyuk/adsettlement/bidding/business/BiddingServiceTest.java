package io.github.hyuk.adsettlement.bidding.business;

import io.github.hyuk.adsettlement.bidding.business.model.AdvertisementCandidate;
import io.github.hyuk.adsettlement.bidding.business.port.AdvertisementCandidatesQueryPort;
import io.github.hyuk.adsettlement.bidding.business.port.PublisherPlacementQueryPort;
import io.github.hyuk.adsettlement.bidding.business.ranking.AdvertisementRanker;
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

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BiddingServiceTest {

    @Mock
    private PublisherPlacementQueryPort publisherPlacementQueryPort;

    @Mock
    private AdvertisementCandidatesQueryPort advertisementCandidatesQueryPort;

    @Mock
    private AdvertisementRanker advertisementRanker;

    @InjectMocks
    private BiddingService biddingService;

    @Test
    @DisplayName("광고 요청 시 지면 검증 후 후보 조회와 랭킹을 수행한다")
    void requestAdvertisementsSuccess() {
        // given
        List<AdvertisementCandidate> candidates =
                List.of(createCandidate(1L));

        AdvertisementCandidate selectedCandidate =
                createCandidate(1L);

        Optional<AdvertisementCandidate> expected =
                Optional.of(selectedCandidate);

        when(advertisementCandidatesQueryPort.findCandidates())
                .thenReturn(candidates);

        when(advertisementRanker.rankSystem(candidates))
                .thenReturn(expected);

        // when
        Optional<AdvertisementCandidate> result =
                biddingService.requestAdvertisements(1L, 10L);

        // then
        assertEquals(expected, result);

        InOrder inOrder = inOrder(
                publisherPlacementQueryPort,
                advertisementCandidatesQueryPort,
                advertisementRanker
        );

        inOrder.verify(publisherPlacementQueryPort)
                .validateActivePlacement(1L, 10L);

        inOrder.verify(advertisementCandidatesQueryPort)
                .findCandidates();

        inOrder.verify(advertisementRanker)
                .rankSystem(candidates);
    }

    @Test
    @DisplayName("광고 지면 검증에 실패하면 후보 조회와 랭킹을 수행하지 않는다")
    void requestAdvertisementsWithInvalidPlacement() {
        // given
        doThrow(new IllegalStateException("광고 지면 검증 실패"))
                .when(publisherPlacementQueryPort)
                .validateActivePlacement(1L, 10L);

        // when & then
        assertThrows(
                IllegalStateException.class,
                () -> biddingService.requestAdvertisements(1L, 10L)
        );

        verifyNoInteractions(advertisementCandidatesQueryPort);
        verifyNoInteractions(advertisementRanker);
    }

    @Test
    @DisplayName("광고 후보가 없으면 빈 결과를 반환한다")
    void requestAdvertisementsWithEmptyCandidates() {
        // given
        List<AdvertisementCandidate> candidates = List.of();

        when(advertisementCandidatesQueryPort.findCandidates())
                .thenReturn(candidates);

        when(advertisementRanker.rankSystem(candidates))
                .thenReturn(Optional.empty());

        // when
        Optional<AdvertisementCandidate> result =
                biddingService.requestAdvertisements(1L, 10L);

        // then
        assertTrue(result.isEmpty());

        verify(publisherPlacementQueryPort)
                .validateActivePlacement(1L, 10L);

        verify(advertisementCandidatesQueryPort)
                .findCandidates();

        verify(advertisementRanker)
                .rankSystem(candidates);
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
                Instant.parse("2026-12-31T23:59:59Z")
        );
    }
}