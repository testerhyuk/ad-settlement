package io.github.hyuk.adsettlement.advertising.business;

import io.github.hyuk.adsettlement.advertising.business.model.AdvertisementDetailResponseModel;
import io.github.hyuk.adsettlement.advertising.business.model.AdvertisementInfo;
import io.github.hyuk.adsettlement.advertising.business.model.AdvertisementResponseModel;
import io.github.hyuk.adsettlement.advertising.business.model.AdvertiserInfo;
import io.github.hyuk.adsettlement.advertising.business.model.CreativeInfo;
import io.github.hyuk.adsettlement.advertising.exception.AdvertisementNotFoundException;
import io.github.hyuk.adsettlement.advertising.exception.AdvertiserNotFoundException;
import io.github.hyuk.adsettlement.advertising.exception.DuplicateAdvertisementNameException;
import io.github.hyuk.adsettlement.advertising.implement.AdvertisementAppender;
import io.github.hyuk.adsettlement.advertising.implement.AdvertisementReader;
import io.github.hyuk.adsettlement.advertising.implement.AdvertiserReader;
import io.github.hyuk.adsettlement.advertising.implement.CreativeReader;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.SortedSet;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdvertisementServiceTest {

    @Mock
    private AdvertisementReader advertisementReader;

    @Mock
    private AdvertisementAppender advertisementAppender;

    @Mock
    private AdvertiserReader advertiserReader;

    @Mock
    private CreativeReader creativeReader;

    @InjectMocks
    private AdvertisementService advertisementService;

    private static final Instant CREATED_AT = Instant.parse("2026-11-28T09:00:00Z");
    private static final Instant STARTED_AT = Instant.parse("2026-12-01T00:00:00Z");
    private static final Instant EXPIRED_AT = Instant.parse("2026-12-31T23:59:59Z");
    private static final SortedSet<String> CATEGORIES = new TreeSet<>(List.of("ALCOHOL", "DATING"));

    @Test
    @DisplayName("광고 등록 성공")
    void register() {
        // given
        when(advertiserReader.getById(1L))
                .thenReturn(new AdvertiserInfo(1L, "A", "1234567890", CREATED_AT));
        when(advertisementAppender.append(
                1L, "V",
                BigDecimal.valueOf(1_000_000), BigDecimal.valueOf(100), BigDecimal.valueOf(10_000),
                "ACTIVE", "PURCHASE", STARTED_AT, EXPIRED_AT,
                "https://shop.example.com/product", CATEGORIES
        )).thenReturn(createAdvertisementInfo(10L));

        // when
        AdvertisementResponseModel response = registerAdvertisement(1L);

        // then
        assertEquals(10L, response.advertisementId());
        assertEquals(1L, response.advertiserId());
        assertEquals("V", response.advertisementName());
        assertEquals(BigDecimal.valueOf(1_000_000), response.budgetAmount());
        assertEquals(BigDecimal.valueOf(100), response.impressionPrice());
        assertEquals(BigDecimal.valueOf(10_000), response.conversionPrice());
        assertEquals("ACTIVE", response.status());
        assertEquals("PURCHASE", response.advertisementType());
        assertEquals(STARTED_AT, response.startedAt());
        assertEquals(EXPIRED_AT, response.expiredAt());
        assertEquals("https://shop.example.com/product", response.landingUrl());
        assertEquals(CATEGORIES, response.categories());

        verify(advertisementReader).validateNotExists(1L, "V");
    }

    @Test
    @DisplayName("동일 광고주에게 이미 등록된 광고 이름으로 등록하면 예외 발생")
    void registerDuplicateAdvertisementName() {
        // given
        when(advertiserReader.getById(1L))
                .thenReturn(new AdvertiserInfo(1L, "A", "1234567890", CREATED_AT));

        doThrow(new DuplicateAdvertisementNameException("이미 등록된 광고입니다."))
                .when(advertisementReader)
                .validateNotExists(1L, "V");

        // when & then
        assertThrows(
                DuplicateAdvertisementNameException.class,
                () -> registerAdvertisement(1L)
        );

        verifyNoInteractions(advertisementAppender);
    }

    @Test
    @DisplayName("존재하지 않는 광고주로 광고 등록 시 예외 발생")
    void registerWithNotFoundAdvertiser() {
        // given
        when(advertiserReader.getById(999L))
                .thenThrow(new AdvertiserNotFoundException("존재하지 않는 광고주입니다."));

        // when & then
        assertThrows(
                AdvertiserNotFoundException.class,
                () -> registerAdvertisement(999L)
        );

        verify(advertisementReader, never()).validateNotExists(anyLong(), anyString());
        verifyNoInteractions(advertisementAppender);
    }

    @Test
    @DisplayName("광고 단건 조회 시 광고주 이름과 소재 목록을 함께 반환")
    void getAdvertisement() {
        // given
        when(advertisementReader.getAdvertisement(10L))
                .thenReturn(createAdvertisementInfo(10L));
        when(advertiserReader.getById(1L))
                .thenReturn(new AdvertiserInfo(1L, "A", "1234567890", CREATED_AT));
        when(creativeReader.getCreativeList(10L))
                .thenReturn(List.of(
                        new CreativeInfo(100L, 10L, "BANNER", "MEDIUM_RECTANGLE", "https://cdn.example.com/a.png", CREATED_AT),
                        new CreativeInfo(101L, 10L, "BANNER", "LEADERBOARD", "https://cdn.example.com/b.png", CREATED_AT)
                ));

        // when
        AdvertisementDetailResponseModel response = advertisementService.getAdvertisement(10L);

        // then
        assertEquals(10L, response.advertisementId());
        assertEquals(1L, response.advertiserId());
        assertEquals("A", response.advertiserName());
        assertEquals("V", response.advertisementName());
        assertEquals(BigDecimal.valueOf(1_000_000), response.budgetAmount());
        assertEquals("ACTIVE", response.status());
        assertEquals("PURCHASE", response.advertisementType());
        assertEquals(CREATED_AT, response.createdAt());
        assertEquals(STARTED_AT, response.startedAt());
        assertEquals(EXPIRED_AT, response.expiredAt());
        assertEquals(CATEGORIES, response.categories());

        assertEquals(2, response.creatives().size());
        assertEquals(100L, response.creatives().get(0).creativeId());
        assertEquals("MEDIUM_RECTANGLE", response.creatives().get(0).size());
        assertEquals("LEADERBOARD", response.creatives().get(1).size());
    }

    @Test
    @DisplayName("소재가 없는 광고는 빈 소재 목록 반환")
    void getAdvertisementWithoutCreatives() {
        // given
        when(advertisementReader.getAdvertisement(10L))
                .thenReturn(createAdvertisementInfo(10L));
        when(advertiserReader.getById(1L))
                .thenReturn(new AdvertiserInfo(1L, "A", "1234567890", CREATED_AT));
        when(creativeReader.getCreativeList(10L))
                .thenReturn(List.of());

        // when
        AdvertisementDetailResponseModel response = advertisementService.getAdvertisement(10L);

        // then
        assertTrue(response.creatives().isEmpty());
    }

    @Test
    @DisplayName("존재하지 않는 광고 조회 시 예외 발생")
    void getAdvertisementNotFound() {
        // given
        when(advertisementReader.getAdvertisement(999L))
                .thenThrow(new AdvertisementNotFoundException("존재하지 않는 광고입니다. advertisementId=999"));

        // when & then
        assertThrows(
                AdvertisementNotFoundException.class,
                () -> advertisementService.getAdvertisement(999L)
        );

        verifyNoInteractions(creativeReader);
    }

    private AdvertisementResponseModel registerAdvertisement(Long advertiserId) {
        return advertisementService.register(
                advertiserId, "V",
                BigDecimal.valueOf(1_000_000), BigDecimal.valueOf(100), BigDecimal.valueOf(10_000),
                "ACTIVE", "PURCHASE", STARTED_AT, EXPIRED_AT,
                "https://shop.example.com/product", CATEGORIES
        );
    }

    private AdvertisementInfo createAdvertisementInfo(Long advertisementId) {
        return new AdvertisementInfo(
                advertisementId,
                1L,
                "V",
                BigDecimal.valueOf(1_000_000),
                BigDecimal.valueOf(100),
                BigDecimal.valueOf(10_000),
                "ACTIVE",
                "PURCHASE",
                CREATED_AT,
                STARTED_AT,
                EXPIRED_AT,
                "https://shop.example.com/product",
                CATEGORIES
        );
    }
}
