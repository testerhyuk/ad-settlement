package io.github.hyuk.adsettlement.advertising.business;

import io.github.hyuk.adsettlement.advertising.business.model.AdvertisementCandidate;
import io.github.hyuk.adsettlement.advertising.business.model.AdvertisementInfo;
import io.github.hyuk.adsettlement.advertising.business.model.CreativeInfo;
import io.github.hyuk.adsettlement.advertising.exception.AdvertisementNotFoundException;
import io.github.hyuk.adsettlement.advertising.implement.AdvertisementReader;
import io.github.hyuk.adsettlement.advertising.implement.CreativeReader;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("광고 조회 서비스 테스트")
class AdvertisementQueryServiceTest {

    private static final List<String> BLOCKED_CATEGORIES = List.of("GAMBLING");
    private static final List<String> FORMATS = List.of("BANNER");
    private static final List<String> SIZES = List.of("LEADERBOARD");

    @Mock
    private AdvertisementReader advertisementReader;

    @Mock
    private CreativeReader creativeReader;

    @InjectMocks
    private AdvertisementQueryService advertisementQueryService;

    @Test
    @DisplayName("광고 후보 조회 및 Business 모델 변환 성공")
    void findCandidatesSuccess() {
        // given
        when(advertisementReader.findCandidates(any(Instant.class), eq(BLOCKED_CATEGORIES), eq(FORMATS), eq(SIZES)))
                .thenReturn(List.of(createAdvertisementInfo(10L), createAdvertisementInfo(20L)));

        // 조회 순서가 섞여 있어도 각자 자기 광고에 묶여야 한다
        CreativeInfo creativeA = createCreativeInfo(1L, 10L);
        CreativeInfo creativeB = createCreativeInfo(2L, 20L);
        CreativeInfo creativeC = createCreativeInfo(3L, 10L);

        when(creativeReader.getSatisfiedCandidates(List.of(10L, 20L), FORMATS, SIZES))
                .thenReturn(List.of(creativeA, creativeB, creativeC));

        Instant before = Instant.now();

        // when
        List<AdvertisementCandidate> result =
                advertisementQueryService.findCandidates(BLOCKED_CATEGORIES, FORMATS, SIZES);

        Instant after = Instant.now();

        // then
        assertEquals(2, result.size());

        AdvertisementCandidate candidate = result.get(0);

        assertEquals(10L, candidate.advertisementId());
        assertEquals(1L, candidate.advertiserId());
        assertEquals("테스트 광고", candidate.advertisementName());
        assertEquals(BigDecimal.valueOf(1_000_000), candidate.budgetAmount());
        assertEquals(BigDecimal.valueOf(100), candidate.impressionPrice());
        assertEquals(BigDecimal.valueOf(10_000), candidate.conversionPrice());
        assertEquals("ACTIVE", candidate.status());
        assertEquals("PURCHASE", candidate.advertisementType());
        assertEquals(Instant.parse("2026-11-28T09:00:00Z"), candidate.createdAt());
        assertEquals(Instant.parse("2026-12-01T00:00:00Z"), candidate.startedAt());
        assertEquals(Instant.parse("2026-12-31T23:59:59Z"), candidate.expiredAt());
        assertEquals("https://shop.example.com/products/10", candidate.landingUrl());
        assertEquals(new TreeSet<>(List.of("GENERAL")), candidate.topics());
        assertEquals(BigDecimal.valueOf(50_000), candidate.averageDailyBudget());
        assertEquals(List.of(creativeA, creativeC), candidate.creatives());
        assertEquals(List.of(creativeB), result.get(1).creatives());

        ArgumentCaptor<Instant> nowCaptor = ArgumentCaptor.forClass(Instant.class);

        verify(advertisementReader).findCandidates(
                nowCaptor.capture(), eq(BLOCKED_CATEGORIES), eq(FORMATS), eq(SIZES)
        );

        assertFalse(nowCaptor.getValue().isBefore(before));
        assertFalse(nowCaptor.getValue().isAfter(after));
    }

    @Test
    @DisplayName("광고 후보가 없으면 빈 목록을 반환")
    void findCandidatesEmpty() {
        // given
        when(advertisementReader.findCandidates(any(Instant.class), eq(BLOCKED_CATEGORIES), eq(FORMATS), eq(SIZES)))
                .thenReturn(List.of());

        // when
        List<AdvertisementCandidate> result =
                advertisementQueryService.findCandidates(BLOCKED_CATEGORIES, FORMATS, SIZES);

        // then
        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    @DisplayName("광고 ID로 광고주 ID 조회 성공")
    void getAdvertiserIdByAdvertisementId() {
        // given
        when(advertisementReader.getAdvertisement(10L)).thenReturn(createAdvertisementInfo(10L));

        // when
        Long advertiserId = advertisementQueryService.getAdvertiserIdByAdvertisementId(10L);

        // then
        assertEquals(1L, advertiserId);
    }

    @Test
    @DisplayName("존재하지 않는 광고로 광고주 ID를 조회하면 예외 발생")
    void getAdvertiserIdByAdvertisementIdNotFound() {
        // given
        when(advertisementReader.getAdvertisement(999L))
                .thenThrow(new AdvertisementNotFoundException("존재하지 않는 광고입니다. advertisementId=999"));

        // when & then
        assertThrows(
                AdvertisementNotFoundException.class,
                () -> advertisementQueryService.getAdvertiserIdByAdvertisementId(999L)
        );
    }

    private CreativeInfo createCreativeInfo(Long creativeId, Long advertisementId) {
        return new CreativeInfo(
                creativeId,
                advertisementId,
                "BANNER",
                "LEADERBOARD",
                "https://cdn.example.com/" + creativeId + ".png",
                Instant.parse("2026-11-28T09:00:00Z")
        );
    }

    private AdvertisementInfo createAdvertisementInfo(Long advertisementId) {
        return new AdvertisementInfo(
                advertisementId,
                1L,
                "테스트 광고",
                BigDecimal.valueOf(1_000_000),
                BigDecimal.valueOf(50_000),
                BigDecimal.valueOf(100),
                BigDecimal.valueOf(10_000),
                "ACTIVE",
                "PURCHASE",
                Instant.parse("2026-11-28T09:00:00Z"),
                Instant.parse("2026-12-01T00:00:00Z"),
                Instant.parse("2026-12-31T23:59:59Z"),
                "https://shop.example.com/products/10",
                new TreeSet<>(List.of("GENERAL")),
                new TreeSet<>()
        );
    }
}
