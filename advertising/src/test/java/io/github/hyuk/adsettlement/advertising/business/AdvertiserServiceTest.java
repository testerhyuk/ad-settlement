package io.github.hyuk.adsettlement.advertising.business;

import io.github.hyuk.adsettlement.advertising.business.model.AdvertisementInfo;
import io.github.hyuk.adsettlement.advertising.business.model.AdvertisementResponseModel;
import io.github.hyuk.adsettlement.advertising.business.model.AdvertiserDetailResponseModel;
import io.github.hyuk.adsettlement.advertising.business.model.AdvertiserInfo;
import io.github.hyuk.adsettlement.advertising.business.model.AdvertiserResponseModel;
import io.github.hyuk.adsettlement.advertising.exception.AdvertiserNotFoundException;
import io.github.hyuk.adsettlement.advertising.exception.DuplicateBusinessRegistrationNumberException;
import io.github.hyuk.adsettlement.advertising.implement.AdvertisementReader;
import io.github.hyuk.adsettlement.advertising.implement.AdvertiserAppender;
import io.github.hyuk.adsettlement.advertising.implement.AdvertiserReader;
import io.github.hyuk.adsettlement.advertising.implement.AdvertiserUpdater;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdvertiserServiceTest {
    @Mock
    private AdvertiserReader advertiserReader;

    @Mock
    private AdvertiserAppender advertiserAppender;

    @Mock
    private AdvertisementReader advertisementReader;

    @Mock
    private AdvertiserUpdater advertiserUpdater;

    @InjectMocks
    private AdvertiserService advertiserService;

    private static final Instant CREATED_AT = Instant.parse("2026-11-28T09:00:00Z");

    @Test
    @DisplayName("광고주 등록 성공")
    void register() {
        // given
        when(advertiserAppender.append("A", "1234567890"))
                .thenReturn(new AdvertiserInfo(1L, "A", "1234567890", "ACTIVE", CREATED_AT));

        // when
        AdvertiserResponseModel response = advertiserService.register("A", "1234567890");

        // then
        assertEquals(1L, response.advertiserId());
        assertEquals("A", response.advertiserName());
        assertEquals("1234567890", response.businessRegistrationNumber());
        assertEquals("ACTIVE", response.status());
        assertEquals(CREATED_AT, response.createdAt());

        verify(advertiserReader).validateNotExists("1234567890");
        verify(advertiserAppender).append("A", "1234567890");
    }

    @Test
    @DisplayName("이미 등록된 사업자등록번호로 광고주 등록 시 예외 발생")
    void checkDuplicateBusinessRegistrationNumberException() {
        // given
        doThrow(new DuplicateBusinessRegistrationNumberException("이미 등록된 사업자등록번호입니다."))
                .when(advertiserReader)
                .validateNotExists("1234567890");

        // when & then
        assertThrows(
                DuplicateBusinessRegistrationNumberException.class,
                () -> advertiserService.register("A", "1234567890")
        );

        verify(advertiserAppender, never()).append(anyString(), anyString());
    }

    @Test
    @DisplayName("광고주 단건 조회 성공")
    void getAdvertiser() {
        // given
        when(advertiserReader.getById(1L))
                .thenReturn(new AdvertiserInfo(1L, "A", "1234567890", "ACTIVE", CREATED_AT));

        // when
        AdvertiserResponseModel response = advertiserService.getAdvertiser(1L);

        // then
        assertEquals(1L, response.advertiserId());
        assertEquals("A", response.advertiserName());
        assertEquals("1234567890", response.businessRegistrationNumber());

        verify(advertiserReader).getById(1L);
    }

    @Test
    @DisplayName("존재하지 않는 광고주 조회 시 예외 발생")
    void getAdvertiserNotFound() {
        // given
        when(advertiserReader.getById(999L))
                .thenThrow(new AdvertiserNotFoundException("존재하지 않는 광고주입니다."));

        // when & then
        assertThrows(
                AdvertiserNotFoundException.class,
                () -> advertiserService.getAdvertiser(999L)
        );
    }

    @Test
    @DisplayName("광고주와 소속 광고 목록 조회 성공")
    void getAdvertiserWithAdvertisementList() {
        // given
        when(advertiserReader.getById(1L))
                .thenReturn(new AdvertiserInfo(1L, "A", "1234567890", "ACTIVE", CREATED_AT));

        AdvertisementInfo advertisementInfo = new AdvertisementInfo(
                10L,
                1L,
                "A 광고",
                BigDecimal.valueOf(1_000_000),
                BigDecimal.valueOf(50_000),
                BigDecimal.valueOf(1_000),
                BigDecimal.valueOf(5_000),
                "ACTIVE",
                "PURCHASE",
                CREATED_AT,
                Instant.parse("2026-12-01T00:00:00Z"),
                Instant.parse("2026-12-31T23:59:59Z"),
                "https://shop.example.com/product/10",
                new TreeSet<>(List.of("FOOD")),
                new TreeSet<>(List.of("ALCOHOL"))
        );

        when(advertisementReader.getAdvertisementList(1L))
                .thenReturn(List.of(advertisementInfo));

        // when
        AdvertiserDetailResponseModel response =
                advertiserService.getAdvertiserWithAdvertisementList(1L);

        // then
        assertEquals(1L, response.advertiserId());
        assertEquals("A", response.advertiserName());

        assertEquals(1, response.advertisements().size());

        AdvertisementResponseModel advertisement = response.advertisements().get(0);

        assertEquals(10L, advertisement.advertisementId());
        assertEquals("A 광고", advertisement.advertisementName());
        assertEquals(BigDecimal.valueOf(1_000_000), advertisement.budgetAmount());
        assertEquals("ACTIVE", advertisement.status());
        assertEquals("https://shop.example.com/product/10", advertisement.landingUrl());
        assertEquals(new TreeSet<>(List.of("ALCOHOL")), advertisement.categories());

        verify(advertiserReader).getById(1L);
        verify(advertisementReader).getAdvertisementList(1L);
    }

    @Test
    @DisplayName("광고주 차단과 해제는 광고주 ID를 Updater에 넘긴다")
    void blockAndUnblock() {
        // when
        advertiserService.blockAdvertiser(1L);
        advertiserService.unblockAdvertiser(2L);

        // then
        verify(advertiserUpdater).block(1L);
        verify(advertiserUpdater).unblock(2L);
        verifyNoMoreInteractions(advertiserUpdater);
    }

    @Test
    @DisplayName("등록된 광고가 없는 광고주는 빈 광고 목록 반환")
    void getAdvertiserWithEmptyAdvertisementList() {
        // given
        when(advertiserReader.getById(1L))
                .thenReturn(new AdvertiserInfo(1L, "신규 광고주", "1234567890", "ACTIVE", CREATED_AT));

        when(advertisementReader.getAdvertisementList(1L))
                .thenReturn(List.of());

        // when
        AdvertiserDetailResponseModel response =
                advertiserService.getAdvertiserWithAdvertisementList(1L);

        // then
        assertEquals(1L, response.advertiserId());
        assertEquals("신규 광고주", response.advertiserName());
        assertTrue(response.advertisements().isEmpty());

        verify(advertisementReader).getAdvertisementList(1L);
    }
}
