package io.github.hyuk.adsettlement.publisher.business;

import io.github.hyuk.adsettlement.publisher.business.model.AdPlacementDetailResponseModel;
import io.github.hyuk.adsettlement.publisher.business.model.AdPlacementInfo;
import io.github.hyuk.adsettlement.publisher.business.model.AdPlacementResponseModel;
import io.github.hyuk.adsettlement.publisher.business.model.PublisherInfo;
import io.github.hyuk.adsettlement.publisher.exception.AdPlacementNotFoundException;
import io.github.hyuk.adsettlement.publisher.exception.AdPlacementPublisherMismatchException;
import io.github.hyuk.adsettlement.publisher.exception.DuplicatePublisherIdAndPlacementNameException;
import io.github.hyuk.adsettlement.publisher.exception.InvalidAdPlacementImageSizeException;
import io.github.hyuk.adsettlement.publisher.exception.InvalidAdPlacementStatusException;
import io.github.hyuk.adsettlement.publisher.exception.PublisherIdNotFoundException;
import io.github.hyuk.adsettlement.publisher.implement.AdPlacementAppender;
import io.github.hyuk.adsettlement.publisher.implement.AdPlacementReader;
import io.github.hyuk.adsettlement.publisher.implement.AdPlacementUpdater;
import io.github.hyuk.adsettlement.publisher.implement.AdPlacementValidator;
import io.github.hyuk.adsettlement.publisher.implement.PublisherReader;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdPlacementServiceTest {
    private static final Long PUBLISHER_ID = 1L;
    private static final Long PLACEMENT_ID = 101L;
    private static final String PLACEMENT_NAME = "상단 배너";
    private static final String SIZE = "MEDIUM_RECTANGLE";

    @Mock
    private AdPlacementReader adPlacementReader;

    @Mock
    private AdPlacementAppender adPlacementAppender;

    @Mock
    private PublisherReader publisherReader;

    // 크기 검사는 실제 규칙(enum 값)으로 확인하려고 실제 객체를 쓴다
    @Spy
    private AdPlacementValidator adPlacementValidator;

    @Mock
    private AdPlacementUpdater adPlacementUpdater;

    @InjectMocks
    private AdPlacementService adPlacementService;

    private Instant createdAt;
    private Instant updatedAt;
    private PublisherInfo publisherInfo;
    private AdPlacementInfo adPlacementInfo;

    @BeforeEach
    void setUp() {
        createdAt = Instant.parse("2026-11-28T09:00:00Z");
        updatedAt = Instant.parse("2026-11-30T12:00:00Z");

        publisherInfo = new PublisherInfo(
                PUBLISHER_ID,
                "테스트 뉴스",
                "https://test.com",
                "VERIFIED",
                true,
                new TreeSet<>(List.of("GENERAL")),
                new TreeSet<>(),
                new TreeSet<>(),
                Instant.parse("2026-11-01T00:00:00Z"),
                null
        );

        adPlacementInfo = new AdPlacementInfo(
                PLACEMENT_ID,
                PUBLISHER_ID,
                PLACEMENT_NAME,
                "ACTIVE",
                true,
                "BANNER",
                SIZE,
                createdAt,
                updatedAt
        );
    }

    @Test
    @DisplayName("광고 지면 등록 성공: 크기 확인 → 퍼블리셔 확인 → 중복 확인 → 저장 순서로 진행하고 저장 결과를 반환한다")
    void register() {
        // given
        when(publisherReader.getById(PUBLISHER_ID)).thenReturn(publisherInfo);
        when(adPlacementAppender.append(publisherInfo, PLACEMENT_NAME, SIZE)).thenReturn(adPlacementInfo);

        // when
        AdPlacementResponseModel response = adPlacementService.register(PLACEMENT_NAME, PUBLISHER_ID, SIZE);

        // then: 저장된 지면 정보가 그대로 응답에 담긴다
        assertEquals(PUBLISHER_ID, response.publisherId());
        assertEquals(PLACEMENT_ID, response.placementId());
        assertEquals(PLACEMENT_NAME, response.placementName());
        assertEquals("ACTIVE", response.status());
        assertEquals("BANNER", response.format());
        assertEquals(SIZE, response.size());
        assertEquals(createdAt, response.createdAt());
        assertEquals(updatedAt, response.updatedAt());

        // then: 순서와 넘기는 값
        InOrder inOrder = inOrder(adPlacementValidator, publisherReader, adPlacementReader, adPlacementAppender);
        inOrder.verify(adPlacementValidator).validateSize(SIZE);
        inOrder.verify(publisherReader).getById(PUBLISHER_ID);
        inOrder.verify(adPlacementReader).validateNotExists(PUBLISHER_ID, PLACEMENT_NAME);
        inOrder.verify(adPlacementAppender).append(publisherInfo, PLACEMENT_NAME, SIZE);
    }

    @ParameterizedTest(name = "크기 \"{0}\"")
    @ValueSource(strings = {"HUGE", "medium_rectangle", "300x250"})
    @DisplayName("잘못된 크기면 예외가 나고 퍼블리셔 조회, 중복 확인, 저장을 하지 않는다")
    void registerInvalidSize(String size) {
        // when & then
        assertThrows(
                InvalidAdPlacementImageSizeException.class,
                () -> adPlacementService.register(PLACEMENT_NAME, PUBLISHER_ID, size)
        );

        verifyNoInteractions(publisherReader, adPlacementReader, adPlacementAppender);
    }

    @Test
    @DisplayName("동일한 퍼블리셔 내에서 광고 지면 이름 중복 시 예외가 나고 저장하지 않는다")
    void registerDuplicatePlacementName() {
        // given
        when(publisherReader.getById(PUBLISHER_ID)).thenReturn(publisherInfo);
        doThrow(new DuplicatePublisherIdAndPlacementNameException("이미 등록된 배너 위치입니다."))
                .when(adPlacementReader).validateNotExists(PUBLISHER_ID, PLACEMENT_NAME);

        // when & then
        assertThrows(
                DuplicatePublisherIdAndPlacementNameException.class,
                () -> adPlacementService.register(PLACEMENT_NAME, PUBLISHER_ID, SIZE)
        );

        verify(adPlacementAppender, never()).append(any(), anyString(), anyString());
    }

    @Test
    @DisplayName("존재하지 않는 퍼블리셔 ID로 등록 시 예외가 나고 중복 확인과 저장을 하지 않는다")
    void registerPublisherNotFound() {
        // given
        when(publisherReader.getById(999L))
                .thenThrow(new PublisherIdNotFoundException("존재하지 않는 퍼블리셔입니다."));

        // when & then
        assertThrows(
                PublisherIdNotFoundException.class,
                () -> adPlacementService.register(PLACEMENT_NAME, 999L, SIZE)
        );

        verify(adPlacementReader, never()).validateNotExists(anyLong(), anyString());
        verify(adPlacementAppender, never()).append(any(), anyString(), anyString());
    }

    @Test
    @DisplayName("광고 지면 단건 조회 성공: 지면의 퍼블리셔 ID로 퍼블리셔를 읽어 두 정보를 합친다")
    void getAdPlacement() {
        // given
        when(adPlacementReader.getAdPlacement(PLACEMENT_ID)).thenReturn(adPlacementInfo);
        when(publisherReader.getById(PUBLISHER_ID)).thenReturn(publisherInfo);

        // when
        AdPlacementDetailResponseModel response = adPlacementService.getAdPlacement(PLACEMENT_ID, PUBLISHER_ID);

        // then: 지면에서 온 값
        assertEquals(PLACEMENT_ID, response.placementId());
        assertEquals(PLACEMENT_NAME, response.placementName());
        assertEquals("ACTIVE", response.status());
        assertEquals("BANNER", response.format());
        assertEquals(SIZE, response.size());
        assertEquals(createdAt, response.createdAt());
        assertEquals(updatedAt, response.updatedAt());

        // then: 퍼블리셔에서 온 값
        assertEquals(PUBLISHER_ID, response.publisherId());
        assertEquals("테스트 뉴스", response.publisherName());
        assertEquals("https://test.com", response.siteUrl());

        verify(publisherReader).getById(adPlacementInfo.publisherId());
    }

    @Test
    @DisplayName("존재하지 않는 광고 지면 조회 시 예외가 나고 퍼블리셔를 조회하지 않는다")
    void getAdPlacementNotFound() {
        // given
        when(adPlacementReader.getAdPlacement(999L))
                .thenThrow(new AdPlacementNotFoundException("존재하지 않는 배너 번호입니다."));

        // when & then
        assertThrows(
                AdPlacementNotFoundException.class,
                () -> adPlacementService.getAdPlacement(999L, PUBLISHER_ID)
        );

        verify(publisherReader, never()).getById(anyLong());
    }

    @Test
    @DisplayName("남의 광고 지면을 조회하면 예외가 나고 퍼블리셔를 조회하지 않는다")
    void getOtherPublishersAdPlacement() {
        // given
        when(adPlacementReader.getAdPlacement(PLACEMENT_ID)).thenReturn(adPlacementInfo);

        // when & then
        assertThrows(
                AdPlacementPublisherMismatchException.class,
                () -> adPlacementService.getAdPlacement(PLACEMENT_ID, 2L)
        );

        verify(publisherReader, never()).getById(anyLong());
    }

    @Test
    @DisplayName("광고 지면 상태 변경 성공: 지면 ID와 상태를 그대로 넘기고 변경 결과를 반환한다")
    void updateStatus() {
        // given
        AdPlacementInfo updated = new AdPlacementInfo(
                PLACEMENT_ID, PUBLISHER_ID, PLACEMENT_NAME, "INACTIVE", false, "BANNER", SIZE, createdAt, updatedAt
        );

        when(adPlacementUpdater.updateStatus(PLACEMENT_ID, "INACTIVE")).thenReturn(updated);

        // when
        AdPlacementResponseModel response = adPlacementService.updateStatus(PLACEMENT_ID, "INACTIVE");

        // then
        assertEquals(PLACEMENT_ID, response.placementId());
        assertEquals("INACTIVE", response.status());
        assertEquals(updatedAt, response.updatedAt());

        verify(adPlacementUpdater).updateStatus(PLACEMENT_ID, "INACTIVE");
    }

    @Test
    @DisplayName("잘못된 상태값이면 Updater의 예외가 그대로 전달된다")
    void updateStatusInvalid() {
        // given
        when(adPlacementUpdater.updateStatus(PLACEMENT_ID, "PAUSED"))
                .thenThrow(new InvalidAdPlacementStatusException("잘못된 광고 지면 상태값입니다."));

        // when & then
        assertThrows(
                InvalidAdPlacementStatusException.class,
                () -> adPlacementService.updateStatus(PLACEMENT_ID, "PAUSED")
        );
    }
}
