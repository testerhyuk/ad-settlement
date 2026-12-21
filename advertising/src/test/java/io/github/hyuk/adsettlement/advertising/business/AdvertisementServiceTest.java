package io.github.hyuk.adsettlement.advertising.business;

import io.github.hyuk.adsettlement.advertising.business.model.AdvertisementDetailResponseModel;
import io.github.hyuk.adsettlement.advertising.business.model.AdvertisementInfo;
import io.github.hyuk.adsettlement.advertising.business.model.AdvertisementResponseModel;
import io.github.hyuk.adsettlement.advertising.business.model.AdvertiserInfo;
import io.github.hyuk.adsettlement.advertising.business.model.CreativeInfo;
import io.github.hyuk.adsettlement.advertising.exception.AdvertisementNotFoundException;
import io.github.hyuk.adsettlement.advertising.exception.AdvertisementOwnerMismatchException;
import io.github.hyuk.adsettlement.advertising.exception.AdvertiserBlockedException;
import io.github.hyuk.adsettlement.advertising.exception.AdvertiserNotFoundException;
import io.github.hyuk.adsettlement.advertising.exception.DuplicateAdvertisementNameException;
import io.github.hyuk.adsettlement.advertising.exception.InvalidAdvertisementStatusException;
import io.github.hyuk.adsettlement.advertising.exception.InvalidAdvertisementTopicException;
import io.github.hyuk.adsettlement.advertising.exception.InvalidAverageDailyBudgetException;
import io.github.hyuk.adsettlement.advertising.implement.AdvertisementAppender;
import io.github.hyuk.adsettlement.advertising.implement.AdvertisementReader;
import io.github.hyuk.adsettlement.advertising.implement.AdvertisementUpdater;
import io.github.hyuk.adsettlement.advertising.implement.AdvertisementValidator;
import io.github.hyuk.adsettlement.advertising.implement.AdvertiserReader;
import io.github.hyuk.adsettlement.advertising.implement.AdvertiserValidator;
import io.github.hyuk.adsettlement.advertising.implement.CreativeReader;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.SortedSet;
import java.util.TreeSet;
import java.util.stream.Stream;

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

    @Mock
    private AdvertisementUpdater advertisementUpdater;

    // 검증 규칙은 실제 객체로 확인한다
    @Spy
    private AdvertisementValidator advertisementValidator;

    @Spy
    private AdvertiserValidator advertiserValidator;

    @InjectMocks
    private AdvertisementService advertisementService;

    private static final Instant CREATED_AT = Instant.parse("2026-11-28T09:00:00Z");
    private static final Instant STARTED_AT = Instant.parse("2026-12-01T00:00:00Z");
    private static final Instant EXPIRED_AT = Instant.parse("2026-12-31T23:59:59Z");
    private static final SortedSet<String> TOPICS = new TreeSet<>(List.of("GAME", "SPORTS"));
    private static final SortedSet<String> CATEGORIES = new TreeSet<>(List.of("ALCOHOL", "DATING"));

    @Test
    @DisplayName("광고 등록 성공")
    void register() {
        // given
        when(advertiserReader.getById(1L))
                .thenReturn(new AdvertiserInfo(1L, "A", "1234567890", "ACTIVE", CREATED_AT));
        when(advertisementAppender.append(
                1L, "V",
                BigDecimal.valueOf(1_000_000), BigDecimal.valueOf(50_000), BigDecimal.valueOf(100), BigDecimal.valueOf(10_000),
                "ACTIVE", "PURCHASE", STARTED_AT, EXPIRED_AT,
                "https://shop.example.com/product", TOPICS, CATEGORIES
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
        assertEquals(BigDecimal.valueOf(50_000), response.averageDailyBudget());
        assertEquals(TOPICS, response.topics());
        assertEquals(CATEGORIES, response.categories());

        verify(advertisementReader).validateNotExists(1L, "V");
    }

    @Test
    @DisplayName("동일 광고주에게 이미 등록된 광고 이름으로 등록하면 예외 발생")
    void registerDuplicateAdvertisementName() {
        // given
        when(advertiserReader.getById(1L))
                .thenReturn(new AdvertiserInfo(1L, "A", "1234567890", "ACTIVE", CREATED_AT));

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
                .thenReturn(new AdvertiserInfo(1L, "A", "1234567890", "ACTIVE", CREATED_AT));
        when(creativeReader.getCreativeList(10L))
                .thenReturn(List.of(
                        new CreativeInfo(100L, 10L, "BANNER", "MEDIUM_RECTANGLE", "https://cdn.example.com/a.png", CREATED_AT),
                        new CreativeInfo(101L, 10L, "BANNER", "LEADERBOARD", "https://cdn.example.com/b.png", CREATED_AT)
                ));

        // when
        AdvertisementDetailResponseModel response = advertisementService.getAdvertisement(10L, 1L);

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
        assertEquals(BigDecimal.valueOf(50_000), response.averageDailyBudget());
        assertEquals(TOPICS, response.topics());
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
                .thenReturn(new AdvertiserInfo(1L, "A", "1234567890", "ACTIVE", CREATED_AT));
        when(creativeReader.getCreativeList(10L))
                .thenReturn(List.of());

        // when
        AdvertisementDetailResponseModel response = advertisementService.getAdvertisement(10L, 1L);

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
                () -> advertisementService.getAdvertisement(999L, 1L)
        );

        verifyNoInteractions(creativeReader);
    }

    static Stream<SortedSet<String>> invalidTopics() {
        return Stream.of(
                new TreeSet<>(),
                new TreeSet<>(List.of("SPORTS", "GAME", "TECH")),
                new TreeSet<>(List.of("CASINO"))
        );
    }

    @ParameterizedTest(name = "주제 {0}")
    @MethodSource("invalidTopics")
    @DisplayName("주제가 0개, 3개이거나 없는 값이면 예외가 나고 저장하지 않는다")
    void registerWithInvalidTopics(SortedSet<String> topics) {
        assertThrows(
                InvalidAdvertisementTopicException.class,
                () -> registerAdvertisement(1L, "ACTIVE", BigDecimal.valueOf(50_000), topics)
        );

        verifyNoInteractions(advertiserReader, advertisementAppender);
    }

    @Test
    @DisplayName("평균 일일예산이 전환 단가와 같고 주제가 1개면 등록된다")
    void registerWithMinimumAverageDailyBudget() {
        // given
        when(advertiserReader.getById(1L))
                .thenReturn(new AdvertiserInfo(1L, "A", "1234567890", "ACTIVE", CREATED_AT));
        when(advertisementAppender.append(
                any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any()
        )).thenReturn(createAdvertisementInfo(10L));

        // when & then
        assertDoesNotThrow(() -> registerAdvertisement(
                1L, "ACTIVE", BigDecimal.valueOf(10_000), new TreeSet<>(List.of("GENERAL"))
        ));
    }

    @Test
    @DisplayName("평균 일일예산이 전환 단가보다 1원이라도 작으면 예외가 나고 저장하지 않는다")
    void registerWithTooSmallAverageDailyBudget() {
        assertThrows(
                InvalidAverageDailyBudgetException.class,
                () -> registerAdvertisement(1L, "ACTIVE", BigDecimal.valueOf(9_999), TOPICS)
        );

        verifyNoInteractions(advertiserReader, advertisementAppender);
    }

    @ParameterizedTest(name = "상태 {0}")
    @ValueSource(strings = {"SUSPENDED", "BANNED"})
    @DisplayName("시스템이나 관리자만 바꿀 수 있는 상태로는 등록할 수 없다")
    void registerWithNotRegistrableStatus(String status) {
        assertThrows(
                InvalidAdvertisementStatusException.class,
                () -> registerAdvertisement(1L, status, BigDecimal.valueOf(50_000), TOPICS)
        );

        verifyNoInteractions(advertiserReader, advertisementAppender);
    }

    @Test
    @DisplayName("차단된 광고주는 광고를 등록할 수 없다")
    void registerWithBlockedAdvertiser() {
        // given
        when(advertiserReader.getById(1L))
                .thenReturn(new AdvertiserInfo(1L, "A", "1234567890", "BLOCKED", CREATED_AT));

        // when & then
        assertThrows(
                AdvertiserBlockedException.class,
                () -> registerAdvertisement(1L)
        );

        verifyNoInteractions(advertisementAppender);
    }

    @Test
    @DisplayName("광고 중지, 해제, 재개는 광고 ID를 Updater에 넘긴다")
    void changeStatus() {
        // given
        when(advertisementReader.getAdvertisement(12L)).thenReturn(createAdvertisementInfo(12L));

        // when
        advertisementService.banAdvertisement(10L);
        advertisementService.unbanAdvertisement(11L);
        advertisementService.resumeAdvertisement(12L, 1L);

        // then
        verify(advertisementUpdater).ban(10L);
        verify(advertisementUpdater).unban(11L);
        verify(advertisementUpdater).resume(12L);
        verifyNoMoreInteractions(advertisementUpdater);
    }

    @Test
    @DisplayName("남의 광고를 조회하거나 재개하면 예외가 나고 상태를 바꾸지 않는다")
    void accessOtherAdvertisersAdvertisement() {
        // given
        when(advertisementReader.getAdvertisement(10L)).thenReturn(createAdvertisementInfo(10L));

        // when & then
        assertThrows(
                AdvertisementOwnerMismatchException.class,
                () -> advertisementService.getAdvertisement(10L, 2L)
        );
        assertThrows(
                AdvertisementOwnerMismatchException.class,
                () -> advertisementService.resumeAdvertisement(10L, 2L)
        );

        verifyNoInteractions(creativeReader, advertisementUpdater);
    }

    private AdvertisementResponseModel registerAdvertisement(Long advertiserId) {
        return registerAdvertisement(advertiserId, "ACTIVE", BigDecimal.valueOf(50_000), TOPICS);
    }

    private AdvertisementResponseModel registerAdvertisement(
            Long advertiserId,
            String status,
            BigDecimal averageDailyBudget,
            SortedSet<String> topics
    ) {
        return advertisementService.register(
                advertiserId, "V",
                BigDecimal.valueOf(1_000_000), averageDailyBudget, BigDecimal.valueOf(100), BigDecimal.valueOf(10_000),
                status, "PURCHASE", STARTED_AT, EXPIRED_AT,
                "https://shop.example.com/product", topics, CATEGORIES
        );
    }

    private AdvertisementInfo createAdvertisementInfo(Long advertisementId) {
        return new AdvertisementInfo(
                advertisementId,
                1L,
                "V",
                BigDecimal.valueOf(1_000_000),
                BigDecimal.valueOf(50_000),
                BigDecimal.valueOf(100),
                BigDecimal.valueOf(10_000),
                "ACTIVE",
                "PURCHASE",
                CREATED_AT,
                STARTED_AT,
                EXPIRED_AT,
                "https://shop.example.com/product",
                TOPICS,
                CATEGORIES
        );
    }
}
