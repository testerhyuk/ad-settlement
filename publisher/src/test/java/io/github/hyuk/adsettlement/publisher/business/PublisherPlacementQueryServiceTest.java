package io.github.hyuk.adsettlement.publisher.business;

import io.github.hyuk.adsettlement.publisher.business.model.AdPlacementInfo;
import io.github.hyuk.adsettlement.publisher.business.model.PublisherInfo;
import io.github.hyuk.adsettlement.publisher.business.model.PublisherPlacementResponse;
import io.github.hyuk.adsettlement.publisher.business.model.PublisherPlacementsResponse;
import io.github.hyuk.adsettlement.publisher.exception.AdPlacementNotFoundException;
import io.github.hyuk.adsettlement.publisher.exception.AdPlacementPublisherMismatchException;
import io.github.hyuk.adsettlement.publisher.exception.InactiveAdPlacementException;
import io.github.hyuk.adsettlement.publisher.exception.OriginMismatchException;
import io.github.hyuk.adsettlement.publisher.exception.PublisherIdNotFoundException;
import io.github.hyuk.adsettlement.publisher.exception.PublisherNotVerifiedException;
import io.github.hyuk.adsettlement.publisher.implement.AdPlacementReader;
import io.github.hyuk.adsettlement.publisher.implement.AdPlacementValidator;
import io.github.hyuk.adsettlement.publisher.implement.DomainNormalizer;
import io.github.hyuk.adsettlement.publisher.implement.PublisherReader;
import io.github.hyuk.adsettlement.publisher.implement.PublisherValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.SortedSet;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PublisherPlacementQueryServiceTest {
    private static final Long PUBLISHER_ID = 1L;
    private static final Long OTHER_PUBLISHER_ID = 2L;
    private static final Long PLACEMENT_ID = 10L;
    private static final String SITE_URL = "https://test.com/home";
    private static final String ORIGIN = "https://test.com";

    @Mock
    private PublisherReader publisherReader;

    @Mock
    private AdPlacementReader adPlacementReader;

    // 검증 규칙(소유, 활성, VERIFIED, 출처)은 실제 객체로 확인한다
    @Spy
    private AdPlacementValidator adPlacementValidator;

    @Spy
    private PublisherValidator publisherValidator = new PublisherValidator(new DomainNormalizer());

    @InjectMocks
    private PublisherPlacementQueryService publisherPlacementQueryService;

    private PublisherInfo verifiedPublisher;

    @BeforeEach
    void setUp() {
        verifiedPublisher = publisher("VERIFIED", true);
    }

    @Test
    @DisplayName("검증을 모두 통과하면 지면 정보와 퍼블리셔의 차단 목록을 함께 돌려준다")
    void validateActivePlacementSuccess() {
        // given
        when(publisherReader.getById(PUBLISHER_ID)).thenReturn(verifiedPublisher);
        when(adPlacementReader.getAdPlacement(PLACEMENT_ID)).thenReturn(placement(PUBLISHER_ID, true));

        // when
        PublisherPlacementResponse response =
                publisherPlacementQueryService.validateActivePlacement(PUBLISHER_ID, PLACEMENT_ID, ORIGIN);

        // then
        assertEquals(PLACEMENT_ID, response.placementId());
        assertEquals("BANNER", response.format());
        assertEquals("MEDIUM_RECTANGLE", response.size());
        assertEquals(List.of("ADULT", "GAMBLING"), List.copyOf(response.blockedCategories()));
        assertEquals(List.of("competitor.com", "rival.co.kr"), List.copyOf(response.blockedDomains()));
    }

    @Test
    @DisplayName("퍼블리셔가 없으면 예외가 나고 지면을 조회하지 않는다")
    void publisherNotFound() {
        // given
        when(publisherReader.getById(PUBLISHER_ID))
                .thenThrow(new PublisherIdNotFoundException("존재하지 않는 퍼블리셔입니다."));

        // when & then
        assertThrows(
                PublisherIdNotFoundException.class,
                () -> publisherPlacementQueryService.validateActivePlacement(PUBLISHER_ID, PLACEMENT_ID, ORIGIN)
        );

        verify(adPlacementReader, never()).getAdPlacement(anyLong());
    }

    @ParameterizedTest(name = "상태 {0}")
    @ValueSource(strings = {"PENDING", "SUSPENDED"})
    @DisplayName("VERIFIED가 아닌 퍼블리셔면 예외가 나고 지면을 조회하지 않는다")
    void publisherNotVerified(String status) {
        // given
        when(publisherReader.getById(PUBLISHER_ID)).thenReturn(publisher(status, false));

        // when & then
        assertThrows(
                PublisherNotVerifiedException.class,
                () -> publisherPlacementQueryService.validateActivePlacement(PUBLISHER_ID, PLACEMENT_ID, ORIGIN)
        );

        verify(adPlacementReader, never()).getAdPlacement(anyLong());
    }

    @ParameterizedTest(name = "Origin \"{0}\"")
    @ValueSource(strings = {
            "https://test.com",
            "http://test.com",
            "HTTPS://Test.COM",
            "https://test.com:8443"
    })
    @DisplayName("Origin의 호스트가 사이트 URL의 호스트와 같으면 스킴, 대소문자, 포트가 달라도 통과한다")
    void originHostMatches(String origin) {
        // given
        when(publisherReader.getById(PUBLISHER_ID)).thenReturn(verifiedPublisher);
        when(adPlacementReader.getAdPlacement(PLACEMENT_ID)).thenReturn(placement(PUBLISHER_ID, true));

        // when & then
        assertDoesNotThrow(() ->
                publisherPlacementQueryService.validateActivePlacement(PUBLISHER_ID, PLACEMENT_ID, origin)
        );
    }

    @ParameterizedTest(name = "Origin \"{0}\"")
    @ValueSource(strings = {
            "https://copy.com",
            "https://www.test.com",
            "https://test.com.evil.com",
            "not a url"
    })
    @DisplayName("Origin의 호스트가 사이트와 다르거나 읽을 수 없으면 예외가 나고 지면을 조회하지 않는다")
    void originMismatch(String origin) {
        // given
        when(publisherReader.getById(PUBLISHER_ID)).thenReturn(verifiedPublisher);

        // when & then
        assertThrows(
                OriginMismatchException.class,
                () -> publisherPlacementQueryService.validateActivePlacement(PUBLISHER_ID, PLACEMENT_ID, origin)
        );

        verify(adPlacementReader, never()).getAdPlacement(anyLong());
    }

    @ParameterizedTest(name = "Origin [{0}]")
    @NullAndEmptySource
    @DisplayName("Origin 헤더가 없거나 비어 있으면 예외가 난다")
    void originMissing(String origin) {
        // given
        when(publisherReader.getById(PUBLISHER_ID)).thenReturn(verifiedPublisher);

        // when & then
        assertThrows(
                OriginMismatchException.class,
                () -> publisherPlacementQueryService.validateActivePlacement(PUBLISHER_ID, PLACEMENT_ID, origin)
        );
    }

    @Test
    @DisplayName("VERIFIED가 아니면서 Origin도 틀리면 VERIFIED 예외가 먼저 난다")
    void notVerifiedCheckedBeforeOrigin() {
        // given
        when(publisherReader.getById(PUBLISHER_ID)).thenReturn(publisher("PENDING", false));

        // when & then
        assertThrows(
                PublisherNotVerifiedException.class,
                () -> publisherPlacementQueryService.validateActivePlacement(PUBLISHER_ID, PLACEMENT_ID, "https://copy.com")
        );
    }

    @Test
    @DisplayName("지면이 없으면 예외가 난다")
    void adPlacementNotFound() {
        // given
        when(publisherReader.getById(PUBLISHER_ID)).thenReturn(verifiedPublisher);
        when(adPlacementReader.getAdPlacement(PLACEMENT_ID))
                .thenThrow(new AdPlacementNotFoundException("존재하지 않는 광고 지면입니다."));

        // when & then
        assertThrows(
                AdPlacementNotFoundException.class,
                () -> publisherPlacementQueryService.validateActivePlacement(PUBLISHER_ID, PLACEMENT_ID, ORIGIN)
        );
    }

    @Test
    @DisplayName("다른 퍼블리셔의 지면이면 예외가 난다")
    void adPlacementPublisherMismatch() {
        // given
        when(publisherReader.getById(PUBLISHER_ID)).thenReturn(verifiedPublisher);
        when(adPlacementReader.getAdPlacement(PLACEMENT_ID)).thenReturn(placement(OTHER_PUBLISHER_ID, true));

        // when & then
        assertThrows(
                AdPlacementPublisherMismatchException.class,
                () -> publisherPlacementQueryService.validateActivePlacement(PUBLISHER_ID, PLACEMENT_ID, ORIGIN)
        );
    }

    @Test
    @DisplayName("퍼블리셔 소유라도 비활성 지면이면 예외가 난다")
    void inactiveAdPlacement() {
        // given
        when(publisherReader.getById(PUBLISHER_ID)).thenReturn(verifiedPublisher);
        when(adPlacementReader.getAdPlacement(PLACEMENT_ID)).thenReturn(placement(PUBLISHER_ID, false));

        // when & then
        assertThrows(
                InactiveAdPlacementException.class,
                () -> publisherPlacementQueryService.validateActivePlacement(PUBLISHER_ID, PLACEMENT_ID, ORIGIN)
        );
    }

    @Test
    @DisplayName("다른 퍼블리셔의 비활성 지면이면 소유 관계 예외가 먼저 난다")
    void mismatchCheckedBeforeInactive() {
        // given
        when(publisherReader.getById(PUBLISHER_ID)).thenReturn(verifiedPublisher);
        when(adPlacementReader.getAdPlacement(PLACEMENT_ID)).thenReturn(placement(OTHER_PUBLISHER_ID, false));

        // when & then
        assertThrows(
                AdPlacementPublisherMismatchException.class,
                () -> publisherPlacementQueryService.validateActivePlacement(PUBLISHER_ID, PLACEMENT_ID, ORIGIN)
        );
    }

    @Test
    @DisplayName("여러 지면이 모두 유효하면 요청 순서대로 돌려주고, 주제와 차단 목록은 한 번만 담는다")
    void validateActivePlacementsSuccess() {
        // given
        List<Long> placementIds = List.of(12L, 10L, 11L);

        when(publisherReader.getById(PUBLISHER_ID)).thenReturn(verifiedPublisher);
        when(adPlacementReader.getAdPlacements(placementIds)).thenReturn(List.of(
                placement(12L, PUBLISHER_ID, true),
                placement(10L, PUBLISHER_ID, true),
                placement(11L, PUBLISHER_ID, true)
        ));

        // when
        PublisherPlacementsResponse response =
                publisherPlacementQueryService.validateActivePlacements(PUBLISHER_ID, placementIds, ORIGIN);

        // then
        assertEquals(
                List.of(
                        new PublisherPlacementsResponse.Placement(12L, "BANNER", "MEDIUM_RECTANGLE"),
                        new PublisherPlacementsResponse.Placement(10L, "BANNER", "MEDIUM_RECTANGLE"),
                        new PublisherPlacementsResponse.Placement(11L, "BANNER", "MEDIUM_RECTANGLE")
                ),
                response.placements()
        );
        assertEquals(sorted("GAME", "SPORTS"), response.topics());
        assertEquals(sorted("ADULT", "GAMBLING"), response.blockedCategories());
        assertEquals(sorted("competitor.com", "rival.co.kr"), response.blockedDomains());
    }

    @Test
    @DisplayName("없는 지면, 다른 퍼블리셔의 지면, 비활성 지면만 빠지고 나머지는 돌려준다")
    void validateActivePlacementsExcludesUnusable() {
        // given: 99번은 없는 지면이라 Reader 결과에 없다
        List<Long> placementIds = List.of(10L, 99L, 11L, 12L, 13L);

        when(publisherReader.getById(PUBLISHER_ID)).thenReturn(verifiedPublisher);
        when(adPlacementReader.getAdPlacements(placementIds)).thenReturn(List.of(
                placement(10L, PUBLISHER_ID, true),
                placement(11L, OTHER_PUBLISHER_ID, true),
                placement(12L, PUBLISHER_ID, false),
                placement(13L, PUBLISHER_ID, true)
        ));

        // when
        PublisherPlacementsResponse response =
                publisherPlacementQueryService.validateActivePlacements(PUBLISHER_ID, placementIds, ORIGIN);

        // then
        assertEquals(
                List.of(10L, 13L),
                response.placements().stream().map(PublisherPlacementsResponse.Placement::placementId).toList()
        );
    }

    @Test
    @DisplayName("유효한 지면이 하나도 없으면 예외 없이 빈 목록을 돌려준다")
    void validateActivePlacementsAllUnusable() {
        // given
        List<Long> placementIds = List.of(10L, 99L);

        when(publisherReader.getById(PUBLISHER_ID)).thenReturn(verifiedPublisher);
        when(adPlacementReader.getAdPlacements(placementIds))
                .thenReturn(List.of(placement(10L, PUBLISHER_ID, false)));

        // when
        PublisherPlacementsResponse response =
                publisherPlacementQueryService.validateActivePlacements(PUBLISHER_ID, placementIds, ORIGIN);

        // then
        assertTrue(response.placements().isEmpty());
    }

    @Test
    @DisplayName("여러 지면 요청도 출처가 다르면 전체를 거절하고 지면을 조회하지 않는다")
    void validateActivePlacementsOriginMismatch() {
        // given
        when(publisherReader.getById(PUBLISHER_ID)).thenReturn(verifiedPublisher);

        // when & then
        assertThrows(
                OriginMismatchException.class,
                () -> publisherPlacementQueryService.validateActivePlacements(
                        PUBLISHER_ID, List.of(10L, 11L), "https://copy.com"
                )
        );

        verify(adPlacementReader, never()).getAdPlacements(anyList());
    }

    @Test
    @DisplayName("여러 지면 요청도 VERIFIED가 아닌 퍼블리셔면 전체를 거절하고 지면을 조회하지 않는다")
    void validateActivePlacementsNotVerified() {
        // given
        when(publisherReader.getById(PUBLISHER_ID)).thenReturn(publisher("SUSPENDED", false));

        // when & then
        assertThrows(
                PublisherNotVerifiedException.class,
                () -> publisherPlacementQueryService.validateActivePlacements(PUBLISHER_ID, List.of(10L, 11L), ORIGIN)
        );

        verify(adPlacementReader, never()).getAdPlacements(anyList());
    }

    private PublisherInfo publisher(String status, boolean verified) {
        return new PublisherInfo(
                PUBLISHER_ID,
                "테스트 뉴스",
                SITE_URL,
                status,
                verified,
                sorted("SPORTS", "GAME"),
                sorted("GAMBLING", "ADULT"),
                sorted("rival.co.kr", "competitor.com"),
                Instant.parse("2026-11-01T00:00:00Z"),
                null
        );
    }

    private AdPlacementInfo placement(Long ownerPublisherId, boolean active) {
        return placement(PLACEMENT_ID, ownerPublisherId, active);
    }

    private AdPlacementInfo placement(Long placementId, Long ownerPublisherId, boolean active) {
        return new AdPlacementInfo(
                placementId,
                ownerPublisherId,
                "상단 배너",
                active ? "ACTIVE" : "INACTIVE",
                active,
                "BANNER",
                "MEDIUM_RECTANGLE",
                Instant.parse("2026-11-28T09:00:00Z"),
                null
        );
    }

    private static SortedSet<String> sorted(String... values) {
        return new TreeSet<>(List.of(values));
    }
}
