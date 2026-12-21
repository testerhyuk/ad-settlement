package io.github.hyuk.adsettlement.advertising.business;

import io.github.hyuk.adsettlement.advertising.business.model.AdvertisementInfo;
import io.github.hyuk.adsettlement.advertising.business.model.CreativeInfo;
import io.github.hyuk.adsettlement.advertising.business.model.CreativeResponseModel;
import io.github.hyuk.adsettlement.advertising.exception.AdvertisementNotFoundException;
import io.github.hyuk.adsettlement.advertising.exception.AdvertisementOwnerMismatchException;
import io.github.hyuk.adsettlement.advertising.implement.AdvertisementReader;
import io.github.hyuk.adsettlement.advertising.implement.AdvertisementValidator;
import io.github.hyuk.adsettlement.advertising.implement.CreativeAppender;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("소재 서비스 테스트")
class CreativeServiceTest {

    @Mock
    private AdvertisementReader advertisementReader;

    @Mock
    private CreativeAppender creativeAppender;

    // 검증 규칙은 실제 객체로 확인한다
    @Spy
    private AdvertisementValidator advertisementValidator;

    @InjectMocks
    private CreativeService creativeService;

    private static final Instant CREATED_AT = Instant.parse("2026-12-15T09:00:00Z");

    @Test
    @DisplayName("소재 등록 성공")
    void register() {
        // given
        when(advertisementReader.getAdvertisement(10L)).thenReturn(createAdvertisementInfo());
        when(creativeAppender.append(10L, "MEDIUM_RECTANGLE", "https://cdn.example.com/a.png"))
                .thenReturn(new CreativeInfo(100L, 10L, "BANNER", "MEDIUM_RECTANGLE", "https://cdn.example.com/a.png", CREATED_AT));

        // when
        CreativeResponseModel response = creativeService.register(10L, 1L, "MEDIUM_RECTANGLE", "https://cdn.example.com/a.png");

        // then
        assertEquals(100L, response.creativeId());
        assertEquals(10L, response.advertisementId());
        assertEquals("BANNER", response.format());
        assertEquals("MEDIUM_RECTANGLE", response.size());
        assertEquals("https://cdn.example.com/a.png", response.imageUrl());
        assertEquals(CREATED_AT, response.createdAt());
    }

    @Test
    @DisplayName("존재하지 않는 광고에 소재를 등록하면 예외가 발생하고 저장하지 않는다")
    void registerWithNotFoundAdvertisement() {
        // given
        when(advertisementReader.getAdvertisement(999L))
                .thenThrow(new AdvertisementNotFoundException("존재하지 않는 광고입니다. advertisementId=999"));

        // when & then
        assertThrows(
                AdvertisementNotFoundException.class,
                () -> creativeService.register(999L, 1L, "MEDIUM_RECTANGLE", "https://cdn.example.com/a.png")
        );

        verifyNoInteractions(creativeAppender);
    }

    @Test
    @DisplayName("남의 광고에 소재를 등록하면 예외가 발생하고 저장하지 않는다")
    void registerToOtherAdvertisersAdvertisement() {
        // given
        when(advertisementReader.getAdvertisement(10L)).thenReturn(createAdvertisementInfo());

        // when & then
        assertThrows(
                AdvertisementOwnerMismatchException.class,
                () -> creativeService.register(10L, 2L, "MEDIUM_RECTANGLE", "https://cdn.example.com/a.png")
        );

        verifyNoInteractions(creativeAppender);
    }

    private AdvertisementInfo createAdvertisementInfo() {
        return new AdvertisementInfo(
                10L, 1L, "V",
                BigDecimal.valueOf(1_000_000), BigDecimal.valueOf(50_000), BigDecimal.valueOf(100), BigDecimal.valueOf(10_000),
                "ACTIVE", "PURCHASE",
                CREATED_AT, CREATED_AT, CREATED_AT.plusSeconds(86_400),
                "https://shop.example.com/product", new TreeSet<>(), new TreeSet<>()
        );
    }
}
