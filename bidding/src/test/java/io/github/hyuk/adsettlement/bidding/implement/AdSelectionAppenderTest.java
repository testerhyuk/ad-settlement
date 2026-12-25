package io.github.hyuk.adsettlement.bidding.implement;

import io.github.hyuk.adsettlement.bidding.business.model.AdvertisementCandidate;
import io.github.hyuk.adsettlement.bidding.business.model.AdvertisementRankingResult;
import io.github.hyuk.adsettlement.bidding.business.properties.BiddingSelectionProperties;
import io.github.hyuk.adsettlement.bidding.persistence.AdSelection;
import io.github.hyuk.adsettlement.bidding.persistence.AdSelectionRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.TreeSet;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@DisplayName("선정 기록 저장 테스트")
class AdSelectionAppenderTest {
    private final AdSelectionRepository adSelectionRepository = mock(AdSelectionRepository.class);
    private final AdSelectionAppender adSelectionAppender = new AdSelectionAppender(
            adSelectionRepository,
            new BiddingSelectionProperties(Duration.ofHours(1))
    );

    @Test
    @DisplayName("소재 ID를 저장하고, 광고 종료일이 유효 시간보다 멀면 선정 시각에 유효 시간을 더해 만료 시각으로 저장한다")
    void appendWithValidDuration() {
        // when
        AdSelection saved = append(Instant.now().plus(Duration.ofDays(1)));

        // then
        assertEquals(7L, saved.getCreativeId());
        assertEquals(saved.getSelectedAt().plus(Duration.ofHours(1)), saved.getExpiresAt());
    }

    @Test
    @DisplayName("광고가 유효 시간보다 먼저 끝나면 광고 종료 시각을 만료 시각으로 저장한다")
    void appendWithAdvertisementEndingSoon() {
        // given
        Instant advertisementExpiredAt = Instant.now().plus(Duration.ofMinutes(10));

        // when & then
        assertEquals(advertisementExpiredAt, append(advertisementExpiredAt).getExpiresAt());
    }

    private AdSelection append(Instant advertisementExpiredAt) {
        when(adSelectionRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        AdvertisementCandidate candidate = new AdvertisementCandidate(
                100L, 1L, "테스트 광고",
                BigDecimal.valueOf(100_000), BigDecimal.valueOf(1_000), BigDecimal.valueOf(10_000),
                "ACTIVE", "SIGN_UP",
                Instant.parse("2026-11-30T00:00:00Z"), Instant.parse("2026-11-01T00:00:00Z"), advertisementExpiredAt,
                "https://shop.example.com", new TreeSet<>(List.of("GENERAL")), BigDecimal.valueOf(50_000), List.of()
        );

        adSelectionAppender.append(
                new AdvertisementRankingResult(candidate, new BigDecimal("0.08"), BigDecimal.valueOf(1_800)),
                1L, 10L, UUID.randomUUID(), 7L
        );

        ArgumentCaptor<AdSelection> captor = ArgumentCaptor.forClass(AdSelection.class);
        verify(adSelectionRepository).save(captor.capture());
        return captor.getValue();
    }
}
