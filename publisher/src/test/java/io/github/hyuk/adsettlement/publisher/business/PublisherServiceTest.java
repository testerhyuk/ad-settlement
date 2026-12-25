package io.github.hyuk.adsettlement.publisher.business;

import io.github.hyuk.adsettlement.publisher.business.model.AdPlacementInfo;
import io.github.hyuk.adsettlement.publisher.business.model.AdPlacementResponseModel;
import io.github.hyuk.adsettlement.publisher.business.model.PublisherDetailResponseModel;
import io.github.hyuk.adsettlement.publisher.business.model.PublisherInfo;
import io.github.hyuk.adsettlement.publisher.business.model.PublisherResponseModel;
import io.github.hyuk.adsettlement.publisher.exception.BlockedDomainsExceededException;
import io.github.hyuk.adsettlement.publisher.exception.DuplicateSiteUrlException;
import io.github.hyuk.adsettlement.publisher.exception.InvalidBlockedCategoryException;
import io.github.hyuk.adsettlement.publisher.exception.InvalidBlockedDomainException;
import io.github.hyuk.adsettlement.publisher.exception.InvalidPublisherStatusException;
import io.github.hyuk.adsettlement.publisher.exception.InvalidPublisherTopicException;
import io.github.hyuk.adsettlement.publisher.exception.PublisherIdNotFoundException;
import io.github.hyuk.adsettlement.publisher.implement.AdPlacementReader;
import io.github.hyuk.adsettlement.publisher.implement.DomainNormalizer;
import io.github.hyuk.adsettlement.publisher.implement.PublisherAppender;
import io.github.hyuk.adsettlement.publisher.implement.PublisherReader;
import io.github.hyuk.adsettlement.publisher.implement.PublisherUpdater;
import io.github.hyuk.adsettlement.publisher.implement.PublisherValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.SortedSet;
import java.util.TreeSet;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PublisherServiceTest {
    private static final Long PUBLISHER_ID = 1L;
    private static final String PUBLISHER_NAME = "테스트 뉴스";
    private static final String SITE_URL = "https://test.com";
    private static final SortedSet<String> TOPICS = sorted("GAME", "SPORTS");

    @Mock
    private PublisherReader publisherReader;

    @Mock
    private PublisherAppender publisherAppender;

    @Mock
    private AdPlacementReader adPlacementReader;

    @Mock
    private PublisherUpdater publisherUpdater;

    // 정규화와 차단 목록 검사는 실제 규칙으로 확인한다
    @Spy
    private DomainNormalizer domainNormalizer;

    @Spy
    private PublisherValidator publisherValidator = new PublisherValidator(new DomainNormalizer());

    @InjectMocks
    private PublisherService publisherService;

    private Instant createdAt;
    private Instant updatedAt;
    private PublisherInfo publisherInfo;

    @BeforeEach
    void setUp() {
        createdAt = Instant.parse("2026-11-28T09:00:00Z");
        updatedAt = Instant.parse("2026-11-30T12:00:00Z");

        publisherInfo = publisher("PENDING", false, sorted("GAMBLING"), sorted("rival.com"));
    }

    @Test
    @DisplayName("퍼블리셔 등록 성공: 도메인을 정규화한 뒤 URL 중복 확인 → 저장 순서로 진행하고 저장 결과를 반환한다")
    void register() {
        // given
        SortedSet<String> categories = sorted("GAMBLING");
        SortedSet<String> inputDomains = sorted("https://www.Rival.com/shop?x=1", "rival.com");
        SortedSet<String> normalizedDomains = sorted("rival.com");

        when(publisherAppender.append(PUBLISHER_NAME, SITE_URL, TOPICS, categories, normalizedDomains))
                .thenReturn(publisherInfo);

        // when
        PublisherResponseModel response = publisherService.register(PUBLISHER_NAME, SITE_URL, TOPICS, categories, inputDomains);

        // then: 저장 결과가 그대로 응답에 담긴다
        assertEquals(PUBLISHER_ID, response.publisherId());
        assertEquals(PUBLISHER_NAME, response.publisherName());
        assertEquals(SITE_URL, response.siteUrl());
        assertEquals("PENDING", response.status());
        assertEquals(TOPICS, response.topics());
        assertEquals(sorted("GAMBLING"), response.blockedCategories());
        assertEquals(sorted("rival.com"), response.blockedDomains());
        assertEquals(createdAt, response.createdAt());

        // then: 중복 확인 → 저장 순서로, 정규화된 도메인을 넘긴다
        InOrder inOrder = inOrder(publisherReader, publisherAppender);
        inOrder.verify(publisherReader).validateNotExists(SITE_URL);
        inOrder.verify(publisherAppender).append(PUBLISHER_NAME, SITE_URL, TOPICS, categories, normalizedDomains);
    }

    @Test
    @DisplayName("차단 목록 없이 등록하면 빈 목록으로 저장한다")
    void registerWithoutBlocklist() {
        // given
        PublisherInfo saved = publisher("PENDING", false, new TreeSet<>(), new TreeSet<>());

        when(publisherAppender.append(PUBLISHER_NAME, SITE_URL, TOPICS, new TreeSet<>(), new TreeSet<>()))
                .thenReturn(saved);

        // when
        PublisherResponseModel response =
                publisherService.register(PUBLISHER_NAME, SITE_URL, TOPICS, new TreeSet<>(), new TreeSet<>());

        // then
        assertTrue(response.blockedCategories().isEmpty());
        assertTrue(response.blockedDomains().isEmpty());
    }

    @Test
    @DisplayName("잘못된 차단 카테고리면 예외가 나고 URL 중복 확인과 저장을 하지 않는다")
    void registerInvalidCategory() {
        // when & then
        assertThrows(
                InvalidBlockedCategoryException.class,
                () -> publisherService.register(PUBLISHER_NAME, SITE_URL, TOPICS, sorted("GAMBLING", "CASINO"), new TreeSet<>())
        );

        verifyNoInteractions(publisherReader, publisherAppender);
    }

    @ParameterizedTest(name = "도메인 \"{0}\"")
    @ValueSource(strings = {"localhost", "hello world", "   "})
    @DisplayName("도메인으로 읽을 수 없는 값이면 예외가 나고 URL 중복 확인과 저장을 하지 않는다")
    void registerInvalidDomain(String domain) {
        // when & then
        assertThrows(
                InvalidBlockedDomainException.class,
                () -> publisherService.register(PUBLISHER_NAME, SITE_URL, TOPICS, new TreeSet<>(), sorted(domain))
        );

        verifyNoInteractions(publisherReader, publisherAppender);
    }

    @Test
    @DisplayName("정규화한 차단 도메인이 500개를 넘으면 예외가 나고 URL 중복 확인과 저장을 하지 않는다")
    void registerTooManyDomains() {
        // when & then
        assertThrows(
                BlockedDomainsExceededException.class,
                () -> publisherService.register(PUBLISHER_NAME, SITE_URL, TOPICS, new TreeSet<>(), domains(501))
        );

        verifyNoInteractions(publisherReader, publisherAppender);
    }

    @Test
    @DisplayName("입력이 501개여도 정규화 후 중복이 빠져 500개면 등록된다")
    void registerDomainsCountedAfterNormalization() {
        // given: 500개 + 그중 하나의 www 버전
        SortedSet<String> input = domains(500);
        input.add("www.site0.com");

        when(publisherAppender.append(eq(PUBLISHER_NAME), eq(SITE_URL), any(), any(), any())).thenReturn(publisherInfo);

        // when
        publisherService.register(PUBLISHER_NAME, SITE_URL, TOPICS, new TreeSet<>(), input);

        // then
        verify(publisherAppender).append(PUBLISHER_NAME, SITE_URL, TOPICS, new TreeSet<>(), domains(500));
    }

    @Test
    @DisplayName("이미 등록된 사이트 URL이면 예외가 나고 저장하지 않는다")
    void registerDuplicateSiteUrl() {
        // given
        doThrow(new DuplicateSiteUrlException("이미 등록된 퍼블리셔입니다."))
                .when(publisherReader).validateNotExists(SITE_URL);

        // when & then
        assertThrows(
                DuplicateSiteUrlException.class,
                () -> publisherService.register(PUBLISHER_NAME, SITE_URL, TOPICS, new TreeSet<>(), new TreeSet<>())
        );

        verify(publisherAppender, never()).append(anyString(), anyString(), any(), any(), any());
    }

    @Test
    @DisplayName("퍼블리셔 단건 조회 성공: 조회한 퍼블리셔 정보를 그대로 반환한다")
    void getPublisher() {
        // given
        when(publisherReader.getById(PUBLISHER_ID)).thenReturn(publisherInfo);

        // when
        PublisherResponseModel response = publisherService.getPublisher(PUBLISHER_ID);

        // then
        assertEquals(PUBLISHER_ID, response.publisherId());
        assertEquals(PUBLISHER_NAME, response.publisherName());
        assertEquals(SITE_URL, response.siteUrl());
        assertEquals("PENDING", response.status());
        assertEquals(TOPICS, response.topics());
        assertEquals(sorted("GAMBLING"), response.blockedCategories());
        assertEquals(sorted("rival.com"), response.blockedDomains());
        assertEquals(createdAt, response.createdAt());
        assertEquals(updatedAt, response.updatedAt());
    }

    @Test
    @DisplayName("존재하지 않는 퍼블리셔 조회 시 예외가 난다")
    void getPublisherNotFound() {
        // given
        when(publisherReader.getById(999L))
                .thenThrow(new PublisherIdNotFoundException("존재하지 않는 퍼블리셔입니다."));

        // when & then
        assertThrows(
                PublisherIdNotFoundException.class,
                () -> publisherService.getPublisher(999L)
        );
    }

    @Test
    @DisplayName("퍼블리셔와 광고 지면 목록 조회 성공: 퍼블리셔 정보와 지면 목록을 순서대로 합친다")
    void getPublisherWithAdPlacementList() {
        // given
        Instant secondCreatedAt = Instant.parse("2026-11-29T10:30:00Z");

        AdPlacementInfo first = new AdPlacementInfo(
                101L, PUBLISHER_ID, "상단 배너", "ACTIVE", true, "BANNER", "MEDIUM_RECTANGLE", createdAt, null
        );
        AdPlacementInfo second = new AdPlacementInfo(
                102L, PUBLISHER_ID, "본문 중간", "INACTIVE", false, "BANNER", "LEADERBOARD", secondCreatedAt, updatedAt
        );

        when(publisherReader.getById(PUBLISHER_ID)).thenReturn(publisherInfo);
        when(adPlacementReader.getAdPlacementList(PUBLISHER_ID)).thenReturn(List.of(first, second));

        // when
        PublisherDetailResponseModel response =
                publisherService.getPublisherWithAdPlacementList(PUBLISHER_ID);

        // then: 퍼블리셔 정보
        assertEquals(PUBLISHER_ID, response.publisherId());
        assertEquals(PUBLISHER_NAME, response.publisherName());
        assertEquals(SITE_URL, response.siteUrl());
        assertEquals("PENDING", response.status());
        assertEquals(TOPICS, response.topics());
        assertEquals(sorted("GAMBLING"), response.blockedCategories());
        assertEquals(sorted("rival.com"), response.blockedDomains());
        assertEquals(createdAt, response.createdAt());
        assertEquals(updatedAt, response.updatedAt());

        // then: 지면 목록 (순서와 모든 필드)
        assertEquals(
                List.of(
                        new AdPlacementResponseModel(
                                PUBLISHER_ID, 101L, "상단 배너", "ACTIVE", "BANNER", "MEDIUM_RECTANGLE", createdAt, null
                        ),
                        new AdPlacementResponseModel(
                                PUBLISHER_ID, 102L, "본문 중간", "INACTIVE", "BANNER", "LEADERBOARD", secondCreatedAt, updatedAt
                        )
                ),
                response.adPlacements()
        );
    }

    @Test
    @DisplayName("등록된 광고 지면이 없으면 빈 목록을 반환한다")
    void getPublisherWithEmptyAdPlacementList() {
        // given
        when(publisherReader.getById(PUBLISHER_ID)).thenReturn(publisherInfo);
        when(adPlacementReader.getAdPlacementList(PUBLISHER_ID)).thenReturn(List.of());

        // when
        PublisherDetailResponseModel response =
                publisherService.getPublisherWithAdPlacementList(PUBLISHER_ID);

        // then
        assertEquals(PUBLISHER_ID, response.publisherId());
        assertNotNull(response.adPlacements());
        assertTrue(response.adPlacements().isEmpty());
    }

    @Test
    @DisplayName("존재하지 않는 퍼블리셔의 지면 목록 조회 시 예외가 나고 지면을 조회하지 않는다")
    void getPublisherWithAdPlacementListNotFound() {
        // given
        when(publisherReader.getById(999L))
                .thenThrow(new PublisherIdNotFoundException("존재하지 않는 퍼블리셔입니다."));

        // when & then
        assertThrows(
                PublisherIdNotFoundException.class,
                () -> publisherService.getPublisherWithAdPlacementList(999L)
        );

        verify(adPlacementReader, never()).getAdPlacementList(anyLong());
    }

    @Test
    @DisplayName("퍼블리셔 상태 변경 성공: ID와 상태를 그대로 넘기고 변경 결과를 반환한다")
    void updateStatus() {
        // given
        PublisherInfo updated = publisher("VERIFIED", true, sorted("GAMBLING"), sorted("rival.com"));

        when(publisherUpdater.updateStatus(PUBLISHER_ID, "VERIFIED")).thenReturn(updated);

        // when
        PublisherResponseModel response = publisherService.updateStatus(PUBLISHER_ID, "VERIFIED");

        // then
        assertEquals("VERIFIED", response.status());
        assertEquals(updatedAt, response.updatedAt());

        verify(publisherUpdater).updateStatus(PUBLISHER_ID, "VERIFIED");
    }

    @Test
    @DisplayName("잘못된 퍼블리셔 상태값이면 Updater의 예외가 그대로 전달된다")
    void updateStatusInvalid() {
        // given
        when(publisherUpdater.updateStatus(PUBLISHER_ID, "ACTIVE"))
                .thenThrow(new InvalidPublisherStatusException("잘못된 퍼블리셔 상태값입니다."));

        // when & then
        assertThrows(
                InvalidPublisherStatusException.class,
                () -> publisherService.updateStatus(PUBLISHER_ID, "ACTIVE")
        );
    }

    @Test
    @DisplayName("차단 카테고리 변경 성공: 받은 목록을 그대로 Updater에 넘기고 변경 결과를 반환한다")
    void updateBlockedCategories() {
        // given
        SortedSet<String> categories = sorted("ADULT", "GAMBLING");
        PublisherInfo updated = publisher("PENDING", false, categories, sorted("rival.com"));

        when(publisherUpdater.updateBlockedCategories(PUBLISHER_ID, categories)).thenReturn(updated);

        // when
        PublisherResponseModel response = publisherService.updateBlockedCategories(PUBLISHER_ID, categories);

        // then
        assertEquals(categories, response.blockedCategories());
        verify(publisherUpdater).updateBlockedCategories(PUBLISHER_ID, categories);
    }

    @Test
    @DisplayName("차단 도메인 변경 성공: 정규화한 목록을 Updater에 넘긴다")
    void updateBlockedDomains() {
        // given
        SortedSet<String> normalized = sorted("competitor.com", "rival.co.kr");
        PublisherInfo updated = publisher("PENDING", false, sorted("GAMBLING"), normalized);

        when(publisherUpdater.updateBlockedDomains(PUBLISHER_ID, normalized)).thenReturn(updated);

        // when
        PublisherResponseModel response = publisherService.updateBlockedDomains(
                PUBLISHER_ID,
                sorted("https://www.Rival.co.kr/shop", "competitor.com", "www.competitor.com")
        );

        // then
        assertEquals(normalized, response.blockedDomains());
        verify(publisherUpdater).updateBlockedDomains(PUBLISHER_ID, normalized);
    }

    @Test
    @DisplayName("빈 목록으로 차단 도메인을 변경하면 빈 목록을 Updater에 넘긴다")
    void updateBlockedDomainsToEmpty() {
        // given
        PublisherInfo updated = publisher("PENDING", false, sorted("GAMBLING"), new TreeSet<>());

        when(publisherUpdater.updateBlockedDomains(PUBLISHER_ID, new TreeSet<>())).thenReturn(updated);

        // when
        PublisherResponseModel response = publisherService.updateBlockedDomains(PUBLISHER_ID, new TreeSet<>());

        // then
        assertTrue(response.blockedDomains().isEmpty());
        verify(publisherUpdater).updateBlockedDomains(PUBLISHER_ID, new TreeSet<>());
    }

    @Test
    @DisplayName("차단 도메인 변경 시 읽을 수 없는 도메인이 있으면 예외가 나고 Updater를 부르지 않는다")
    void updateBlockedDomainsInvalid() {
        // when & then
        assertThrows(
                InvalidBlockedDomainException.class,
                () -> publisherService.updateBlockedDomains(PUBLISHER_ID, sorted("competitor.com", "localhost"))
        );

        verifyNoInteractions(publisherUpdater);
    }

    @Test
    @DisplayName("차단 도메인 변경 시 정규화한 도메인이 500개를 넘으면 예외가 나고 Updater를 부르지 않는다")
    void updateBlockedDomainsTooMany() {
        // when & then
        assertThrows(
                BlockedDomainsExceededException.class,
                () -> publisherService.updateBlockedDomains(PUBLISHER_ID, domains(501))
        );

        verifyNoInteractions(publisherUpdater);
    }

    static Stream<SortedSet<String>> invalidTopics() {
        return Stream.of(
                new TreeSet<>(),
                sorted("SPORTS", "GAME", "TECH"),
                sorted("CASINO"),
                sorted("SPORTS", "sports")
        );
    }

    @Test
    @DisplayName("주제를 1개만 골라도 등록된다")
    void registerSingleTopic() {
        // given
        when(publisherAppender.append(PUBLISHER_NAME, SITE_URL, sorted("GENERAL"), new TreeSet<>(), new TreeSet<>()))
                .thenReturn(publisherInfo);

        // when
        publisherService.register(PUBLISHER_NAME, SITE_URL, sorted("GENERAL"), new TreeSet<>(), new TreeSet<>());

        // then
        verify(publisherAppender)
                .append(PUBLISHER_NAME, SITE_URL, sorted("GENERAL"), new TreeSet<>(), new TreeSet<>());
    }

    @ParameterizedTest(name = "주제 {0}")
    @MethodSource("invalidTopics")
    @DisplayName("주제가 0개, 3개이거나 없는 값이면 예외가 나고 URL 중복 확인과 저장을 하지 않는다")
    void registerInvalidTopics(SortedSet<String> topics) {
        // when & then
        assertThrows(
                InvalidPublisherTopicException.class,
                () -> publisherService.register(PUBLISHER_NAME, SITE_URL, topics, new TreeSet<>(), new TreeSet<>())
        );

        verifyNoInteractions(publisherReader, publisherAppender);
    }

    @Test
    @DisplayName("주제 변경 성공: 받은 주제를 Updater에 넘기고 변경 결과를 반환한다")
    void updateTopics() {
        // given
        when(publisherUpdater.updateTopics(PUBLISHER_ID, TOPICS)).thenReturn(publisherInfo);

        // when
        PublisherResponseModel response = publisherService.updateTopics(PUBLISHER_ID, TOPICS);

        // then
        assertEquals(TOPICS, response.topics());
        verify(publisherUpdater).updateTopics(PUBLISHER_ID, TOPICS);
    }

    @ParameterizedTest(name = "주제 {0}")
    @MethodSource("invalidTopics")
    @DisplayName("주제 변경 시 주제가 0개, 3개이거나 없는 값이면 예외가 나고 Updater를 부르지 않는다")
    void updateTopicsInvalid(SortedSet<String> topics) {
        // when & then
        assertThrows(
                InvalidPublisherTopicException.class,
                () -> publisherService.updateTopics(PUBLISHER_ID, topics)
        );

        verifyNoInteractions(publisherUpdater);
    }

    @Test
    @DisplayName("존재하지 않는 퍼블리셔의 주제를 변경하면 예외가 그대로 전달된다")
    void updateTopicsNotFound() {
        // given
        when(publisherUpdater.updateTopics(999L, TOPICS))
                .thenThrow(new PublisherIdNotFoundException("존재하지 않는 퍼블리셔입니다."));

        // when & then
        assertThrows(
                PublisherIdNotFoundException.class,
                () -> publisherService.updateTopics(999L, TOPICS)
        );
    }

    private PublisherInfo publisher(
            String status,
            boolean verified,
            SortedSet<String> blockedCategories,
            SortedSet<String> blockedDomains
    ) {
        return new PublisherInfo(
                PUBLISHER_ID,
                PUBLISHER_NAME,
                SITE_URL,
                status,
                verified,
                TOPICS,
                blockedCategories,
                blockedDomains,
                createdAt,
                updatedAt
        );
    }

    private static SortedSet<String> sorted(String... values) {
        return new TreeSet<>(List.of(values));
    }

    // site0.com ~ site{count-1}.com
    private static SortedSet<String> domains(int count) {
        SortedSet<String> domains = new TreeSet<>();
        IntStream.range(0, count).forEach(i -> domains.add("site" + i + ".com"));
        return domains;
    }
}
