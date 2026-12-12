package io.github.hyuk.adsettlement.advertising.business;

import io.github.hyuk.adsettlement.advertising.business.model.AdvertisementCandidate;
import io.github.hyuk.adsettlement.advertising.business.properties.PurchaseConversionLimitProperties;
import io.github.hyuk.adsettlement.advertising.exception.AdvertisementNotFoundException;
import io.github.hyuk.adsettlement.advertising.persistence.Advertisement;
import io.github.hyuk.adsettlement.advertising.persistence.AdvertisementRepository;
import io.github.hyuk.adsettlement.advertising.persistence.Advertiser;
import io.github.hyuk.adsettlement.advertising.persistence.enums.AdvertisementStatus;
import io.github.hyuk.adsettlement.advertising.persistence.enums.AdvertisementType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("광고 후보 조회 서비스 테스트")
class AdvertisementQueryServiceTest {

    private static final int PURCHASE_MAX_BILLING_COUNT = 5;

    @Mock
    private AdvertisementRepository advertisementRepository;

    private AdvertisementQueryService advertisementQueryService;

    @BeforeEach
    void setUp() {
        // 설정값 record는 목으로 주입할 수 없어 직접 생성해서 넘긴다
        advertisementQueryService = new AdvertisementQueryService(
                advertisementRepository,
                new PurchaseConversionLimitProperties(PURCHASE_MAX_BILLING_COUNT)
        );
    }

    @Test
    @DisplayName("광고 후보 조회 및 Business 모델 변환 성공")
    void findCandidatesSuccess() {
        // given
        Advertisement advertisement = createAdvertisement();

        when(advertisementRepository.findCandidates(any(Instant.class), eq(PURCHASE_MAX_BILLING_COUNT)))
                .thenReturn(List.of(advertisement));

        Instant before = Instant.now();

        // when
        List<AdvertisementCandidate> result =
                advertisementQueryService.findCandidates();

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
        assertEquals(
                Instant.parse("2026-11-28T09:00:00Z"),
                candidate.createdAt()
        );
        assertEquals(
                Instant.parse("2026-12-01T00:00:00Z"),
                candidate.startedAt()
        );
        assertEquals(
                Instant.parse("2026-12-31T23:59:59Z"),
                candidate.expiredAt()
        );
        assertEquals(
                "https://shop.example.com/products/10",
                candidate.landingUrl()
        );

        ArgumentCaptor<Instant> nowCaptor =
                ArgumentCaptor.forClass(Instant.class);

        verify(advertisementRepository).findCandidates(nowCaptor.capture(), eq(PURCHASE_MAX_BILLING_COUNT));

        assertFalse(nowCaptor.getValue().isBefore(before));
        assertFalse(nowCaptor.getValue().isAfter(after));
    }

    @Test
    @DisplayName("광고 후보가 없으면 빈 목록을 반환")
    void findCandidatesEmpty() {
        // given
        when(advertisementRepository.findCandidates(any(Instant.class), eq(PURCHASE_MAX_BILLING_COUNT)))
                .thenReturn(List.of());

        // when
        List<AdvertisementCandidate> result =
                advertisementQueryService.findCandidates();

        // then
        assertNotNull(result);
        assertTrue(result.isEmpty());

        verify(advertisementRepository).findCandidates(any(Instant.class), eq(PURCHASE_MAX_BILLING_COUNT));
    }

    @Test
    @DisplayName("예산 복구 성공")
    void restoreSuccess() {
        // given
        BigDecimal restoreAmount = new BigDecimal("250.000");

        when(advertisementRepository.restoreBudget(10L, restoreAmount)).thenReturn(1);

        // when
        advertisementQueryService.restore(10L, restoreAmount);

        // then
        verify(advertisementRepository).restoreBudget(10L, restoreAmount);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"0", "0.000", "-1"})
    @DisplayName("복구 금액이 없거나 0 이하면 예외가 발생하고 예산을 바꾸지 않는다")
    void restoreInvalidAmount(BigDecimal restoreAmount) {
        // when & then
        assertThrows(
                IllegalArgumentException.class,
                () -> advertisementQueryService.restore(10L, restoreAmount)
        );

        verifyNoInteractions(advertisementRepository);
    }

    @Test
    @DisplayName("존재하지 않는 광고의 예산을 복구하면 예외 발생")
    void restoreNotFound() {
        // given
        when(advertisementRepository.restoreBudget(eq(999L), any(BigDecimal.class))).thenReturn(0);

        // when & then
        assertThrows(
                AdvertisementNotFoundException.class,
                () -> advertisementQueryService.restore(999L, new BigDecimal("250"))
        );
    }

    private Advertisement createAdvertisement() {
        Advertiser advertiser = mock(Advertiser.class);
        Advertisement advertisement = mock(Advertisement.class);

        when(advertiser.getAdvertiserId()).thenReturn(1L);

        when(advertisement.getAdvertisementId()).thenReturn(10L);
        when(advertisement.getAdvertiser()).thenReturn(advertiser);
        when(advertisement.getAdvertisementName()).thenReturn("테스트 광고");
        when(advertisement.getBudgetAmount())
                .thenReturn(BigDecimal.valueOf(1_000_000));
        when(advertisement.getImpressionPrice())
                .thenReturn(BigDecimal.valueOf(100));
        when(advertisement.getConversionPrice())
                .thenReturn(BigDecimal.valueOf(10_000));
        when(advertisement.getStatus())
                .thenReturn(AdvertisementStatus.ACTIVE);
        when(advertisement.getAdvertisementType())
                .thenReturn(AdvertisementType.PURCHASE);
        when(advertisement.getCreatedAt())
                .thenReturn(Instant.parse("2026-11-28T09:00:00Z"));
        when(advertisement.getStartedAt())
                .thenReturn(Instant.parse("2026-12-01T00:00:00Z"));
        when(advertisement.getExpiredAt())
                .thenReturn(Instant.parse("2026-12-31T23:59:59Z"));
        when(advertisement.getLandingUrl())
                .thenReturn("https://shop.example.com/products/10");

        return advertisement;
    }
}