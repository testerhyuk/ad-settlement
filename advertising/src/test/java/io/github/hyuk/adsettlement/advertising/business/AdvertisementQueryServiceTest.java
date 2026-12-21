package io.github.hyuk.adsettlement.advertising.business;

import io.github.hyuk.adsettlement.advertising.business.model.AdvertisementCandidate;
import io.github.hyuk.adsettlement.advertising.business.model.AdvertisementInfo;
import io.github.hyuk.adsettlement.advertising.business.properties.PurchaseConversionLimitProperties;
import io.github.hyuk.adsettlement.advertising.exception.AdvertisementNotFoundException;
import io.github.hyuk.adsettlement.advertising.implement.AdvertisementReader;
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
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("광고 조회 서비스 테스트")
class AdvertisementQueryServiceTest {

    private static final int PURCHASE_MAX_BILLING_COUNT = 5;

    @Mock
    private AdvertisementReader advertisementReader;

    private AdvertisementQueryService advertisementQueryService;

    @BeforeEach
    void setUp() {
        // 설정값 record는 목으로 주입할 수 없어 직접 생성해서 넘긴다
        advertisementQueryService = new AdvertisementQueryService(
                advertisementReader,
                new PurchaseConversionLimitProperties(PURCHASE_MAX_BILLING_COUNT)
        );
    }

    @Test
    @DisplayName("광고 후보 조회 및 Business 모델 변환 성공")
    void findCandidatesSuccess() {
        // given
        when(advertisementReader.findCandidates(any(Instant.class), eq(PURCHASE_MAX_BILLING_COUNT)))
                .thenReturn(List.of(createAdvertisementInfo()));

        Instant before = Instant.now();

        // when
        List<AdvertisementCandidate> result = advertisementQueryService.findCandidates();

        Instant after = Instant.now();

        // then
        assertEquals(1, result.size());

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

        ArgumentCaptor<Instant> nowCaptor = ArgumentCaptor.forClass(Instant.class);

        verify(advertisementReader).findCandidates(nowCaptor.capture(), eq(PURCHASE_MAX_BILLING_COUNT));

        assertFalse(nowCaptor.getValue().isBefore(before));
        assertFalse(nowCaptor.getValue().isAfter(after));
    }

    @Test
    @DisplayName("광고 후보가 없으면 빈 목록을 반환")
    void findCandidatesEmpty() {
        // given
        when(advertisementReader.findCandidates(any(Instant.class), eq(PURCHASE_MAX_BILLING_COUNT)))
                .thenReturn(List.of());

        // when
        List<AdvertisementCandidate> result = advertisementQueryService.findCandidates();

        // then
        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    @DisplayName("광고 ID로 광고주 ID 조회 성공")
    void getAdvertiserIdByAdvertisementId() {
        // given
        when(advertisementReader.getAdvertisement(10L)).thenReturn(createAdvertisementInfo());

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

    private AdvertisementInfo createAdvertisementInfo() {
        return new AdvertisementInfo(
                10L,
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
