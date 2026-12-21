package io.github.hyuk.adsettlement.publisher.presentation;

import io.github.hyuk.adsettlement.publisher.business.PublisherService;
import io.github.hyuk.adsettlement.publisher.business.model.AdPlacementResponseModel;
import io.github.hyuk.adsettlement.publisher.business.model.PublisherDetailResponseModel;
import io.github.hyuk.adsettlement.publisher.business.model.PublisherResponseModel;
import io.github.hyuk.adsettlement.publisher.exception.BlockedDomainsExceededException;
import io.github.hyuk.adsettlement.publisher.exception.DuplicateSiteUrlException;
import io.github.hyuk.adsettlement.publisher.exception.InvalidBlockedCategoryException;
import io.github.hyuk.adsettlement.publisher.exception.InvalidBlockedDomainException;
import io.github.hyuk.adsettlement.publisher.exception.InvalidPublisherStatusException;
import io.github.hyuk.adsettlement.publisher.exception.InvalidPublisherTopicException;
import io.github.hyuk.adsettlement.publisher.exception.PublisherIdNotFoundException;
import io.github.hyuk.adsettlement.publisher.presentation.advice.PublisherExceptionHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;
import java.util.SortedSet;
import java.util.TreeSet;
import java.util.stream.Stream;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest
@Import({
        PublisherController.class,
        PublisherExceptionHandler.class
})
class PublisherControllerTest {
    private static final Long PUBLISHER_ID = 1L;
    private static final String PUBLISHER_NAME = "테스트 뉴스";
    private static final String SITE_URL = "https://test.com";
    private static final SortedSet<String> TOPICS = sorted("GAME", "SPORTS");

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PublisherService publisherService;

    private Instant createdAt;
    private Instant updatedAt;

    @BeforeEach
    void setUp() {
        createdAt = Instant.parse("2026-11-28T09:00:00Z");
        updatedAt = Instant.parse("2026-11-30T12:00:00Z");
    }

    @Test
    @DisplayName("퍼블리셔 등록 성공: 본문 값을 제자리에 넘기고 201과 등록 결과를 반환한다")
    void register() throws Exception {
        // given
        SortedSet<String> categories = sorted("ADULT", "GAMBLING");
        SortedSet<String> domains = sorted("competitor.com");

        when(publisherService.register(PUBLISHER_NAME, SITE_URL, TOPICS, categories, domains))
                .thenReturn(responseModel(PUBLISHER_NAME, SITE_URL, "PENDING", categories, domains));

        // when & then
        mockMvc.perform(post("/api/v1/publishers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "publisherName": "테스트 뉴스",
                                    "siteUrl": "https://test.com",
                                    "topics": ["SPORTS", "GAME"],
                                    "blockedCategories": ["GAMBLING", "ADULT"],
                                    "blockedDomains": ["competitor.com"]
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.publisherId").value(PUBLISHER_ID))
                .andExpect(jsonPath("$.publisherName").value(PUBLISHER_NAME))
                .andExpect(jsonPath("$.siteUrl").value(SITE_URL))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.topics[0]").value("GAME"))
                .andExpect(jsonPath("$.topics[1]").value("SPORTS"))
                .andExpect(jsonPath("$.blockedCategories[0]").value("ADULT"))
                .andExpect(jsonPath("$.blockedCategories[1]").value("GAMBLING"))
                .andExpect(jsonPath("$.blockedDomains[0]").value("competitor.com"))
                .andExpect(jsonPath("$.createdAt").value("2026-11-28T09:00:00Z"))
                .andExpect(jsonPath("$.updatedAt").value("2026-11-30T12:00:00Z"));

        verify(publisherService).register(PUBLISHER_NAME, SITE_URL, TOPICS, categories, domains);
    }

    @Test
    @DisplayName("차단 목록 필드 없이 등록하면 빈 목록으로 서비스에 넘긴다")
    void registerWithoutBlocklist() throws Exception {
        // given
        when(publisherService.register(PUBLISHER_NAME, SITE_URL, TOPICS, new TreeSet<>(), new TreeSet<>()))
                .thenReturn(responseModel(PUBLISHER_NAME, SITE_URL, "PENDING", new TreeSet<>(), new TreeSet<>()));

        // when & then
        mockMvc.perform(post("/api/v1/publishers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody(PUBLISHER_NAME, SITE_URL)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.blockedCategories").isEmpty())
                .andExpect(jsonPath("$.blockedDomains").isEmpty());

        verify(publisherService).register(PUBLISHER_NAME, SITE_URL, TOPICS, new TreeSet<>(), new TreeSet<>());
    }

    @Test
    @DisplayName("중복된 사이트 URL로 등록 시 409와 메시지를 반환한다")
    void registerDuplicateSiteUrl() throws Exception {
        // given
        when(publisherService.register(PUBLISHER_NAME, SITE_URL, TOPICS, new TreeSet<>(), new TreeSet<>()))
                .thenThrow(new DuplicateSiteUrlException("이미 등록된 퍼블리셔입니다."));

        // when & then
        mockMvc.perform(post("/api/v1/publishers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody(PUBLISHER_NAME, SITE_URL)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("이미 등록된 퍼블리셔입니다."));
    }

    static Stream<Arguments> invalidRequests() {
        return Stream.of(
                Arguments.of("퍼블리셔 이름이 빈 문자열", requestBody("", SITE_URL)),
                Arguments.of("퍼블리셔 이름이 공백만", requestBody("   ", SITE_URL)),
                Arguments.of("퍼블리셔 이름이 100자 초과", requestBody("가".repeat(101), SITE_URL)),
                Arguments.of("사이트 URL이 빈 문자열", requestBody(PUBLISHER_NAME, "")),
                Arguments.of("사이트 URL이 255자 초과", requestBody(PUBLISHER_NAME, "https://" + "a".repeat(248))),
                Arguments.of("퍼블리셔 이름 필드 누락", """
                        { "siteUrl": "https://test.com", "topics": ["SPORTS"] }
                        """),
                Arguments.of("사이트 URL 필드 누락", """
                        { "publisherName": "테스트 뉴스", "topics": ["SPORTS"] }
                        """),
                Arguments.of("주제 필드 누락", """
                        { "publisherName": "테스트 뉴스", "siteUrl": "https://test.com" }
                        """),
                Arguments.of("주제가 0개", """
                        { "publisherName": "테스트 뉴스", "siteUrl": "https://test.com", "topics": [] }
                        """),
                Arguments.of("주제가 3개", """
                        { "publisherName": "테스트 뉴스", "siteUrl": "https://test.com", "topics": ["SPORTS", "GAME", "TECH"] }
                        """)
        );
    }

    @ParameterizedTest(name = "{0}이면 400")
    @MethodSource("invalidRequests")
    @DisplayName("요청 값 검증에 실패하면 400을 반환하고 서비스를 호출하지 않는다")
    void registerInvalidRequest(String description, String body) throws Exception {
        // when & then
        mockMvc.perform(post("/api/v1/publishers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(publisherService);
    }

    @Test
    @DisplayName("이름 100자, URL 255자는 경계값이라 등록된다")
    void registerMaxLength() throws Exception {
        // given
        String maxName = "가".repeat(100);
        String maxUrl = "https://" + "a".repeat(247);

        when(publisherService.register(maxName, maxUrl, TOPICS, new TreeSet<>(), new TreeSet<>()))
                .thenReturn(responseModel(maxName, maxUrl, "PENDING", new TreeSet<>(), new TreeSet<>()));

        // when & then
        mockMvc.perform(post("/api/v1/publishers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody(maxName, maxUrl)))
                .andExpect(status().isCreated());

        verify(publisherService).register(maxName, maxUrl, TOPICS, new TreeSet<>(), new TreeSet<>());
    }

    @Test
    @DisplayName("등록 시 잘못된 차단 카테고리면 400과 메시지를 반환한다")
    void registerInvalidCategory() throws Exception {
        // given
        when(publisherService.register(PUBLISHER_NAME, SITE_URL, TOPICS, sorted("CASINO"), new TreeSet<>()))
                .thenThrow(new InvalidBlockedCategoryException("잘못된 카테고리입니다."));

        // when & then
        mockMvc.perform(post("/api/v1/publishers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "publisherName": "테스트 뉴스",
                                    "siteUrl": "https://test.com",
                                    "topics": ["SPORTS", "GAME"],
                                    "blockedCategories": ["CASINO"]
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("잘못된 카테고리입니다."));
    }

    @Test
    @DisplayName("퍼블리셔 단건 조회 성공: 경로의 ID로 조회하고 200과 퍼블리셔 정보를 반환한다")
    void getPublisher() throws Exception {
        // given
        when(publisherService.getPublisher(PUBLISHER_ID))
                .thenReturn(responseModel(PUBLISHER_NAME, SITE_URL, "VERIFIED", sorted("GAMBLING"), sorted("rival.com")));

        // when & then
        mockMvc.perform(get("/api/v1/publishers/{publisherId}", PUBLISHER_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.publisherId").value(PUBLISHER_ID))
                .andExpect(jsonPath("$.publisherName").value(PUBLISHER_NAME))
                .andExpect(jsonPath("$.siteUrl").value(SITE_URL))
                .andExpect(jsonPath("$.status").value("VERIFIED"))
                .andExpect(jsonPath("$.topics[0]").value("GAME"))
                .andExpect(jsonPath("$.topics[1]").value("SPORTS"))
                .andExpect(jsonPath("$.blockedCategories[0]").value("GAMBLING"))
                .andExpect(jsonPath("$.blockedDomains[0]").value("rival.com"))
                .andExpect(jsonPath("$.createdAt").value("2026-11-28T09:00:00Z"))
                .andExpect(jsonPath("$.updatedAt").value("2026-11-30T12:00:00Z"));

        verify(publisherService).getPublisher(PUBLISHER_ID);
    }

    @Test
    @DisplayName("존재하지 않는 퍼블리셔 조회 시 404와 메시지를 반환한다")
    void getPublisherNotFound() throws Exception {
        // given
        when(publisherService.getPublisher(999L))
                .thenThrow(new PublisherIdNotFoundException("존재하지 않는 퍼블리셔입니다."));

        // when & then
        mockMvc.perform(get("/api/v1/publishers/{publisherId}", 999L))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("존재하지 않는 퍼블리셔입니다."));
    }

    @Test
    @DisplayName("퍼블리셔와 광고 지면 목록 조회 성공: 지면마다 모든 필드가 제자리에 담긴다")
    void getPublisherWithAdPlacementList() throws Exception {
        // given
        Instant secondCreatedAt = Instant.parse("2026-11-29T10:30:00Z");

        AdPlacementResponseModel first = new AdPlacementResponseModel(
                PUBLISHER_ID, 101L, "상단 배너", "ACTIVE", "BANNER", "MEDIUM_RECTANGLE", createdAt, null
        );
        AdPlacementResponseModel second = new AdPlacementResponseModel(
                PUBLISHER_ID, 102L, "본문 중간", "INACTIVE", "BANNER", "LEADERBOARD", secondCreatedAt, updatedAt
        );

        when(publisherService.getPublisherWithAdPlacementList(PUBLISHER_ID))
                .thenReturn(detailModel(List.of(first, second)));

        // when & then
        mockMvc.perform(get("/api/v1/publishers/{publisherId}/ad-placements", PUBLISHER_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.publisherId").value(PUBLISHER_ID))
                .andExpect(jsonPath("$.publisherName").value(PUBLISHER_NAME))
                .andExpect(jsonPath("$.siteUrl").value(SITE_URL))
                .andExpect(jsonPath("$.status").value("VERIFIED"))
                .andExpect(jsonPath("$.topics[0]").value("GAME"))
                .andExpect(jsonPath("$.topics[1]").value("SPORTS"))
                .andExpect(jsonPath("$.blockedCategories[0]").value("GAMBLING"))
                .andExpect(jsonPath("$.blockedDomains[0]").value("rival.com"))
                .andExpect(jsonPath("$.createdAt").value("2026-11-28T09:00:00Z"))
                .andExpect(jsonPath("$.updatedAt").value("2026-11-30T12:00:00Z"))
                .andExpect(jsonPath("$.adPlacements.length()").value(2))

                .andExpect(jsonPath("$.adPlacements[0].publisherId").value(PUBLISHER_ID))
                .andExpect(jsonPath("$.adPlacements[0].placementId").value(101))
                .andExpect(jsonPath("$.adPlacements[0].placementName").value("상단 배너"))
                .andExpect(jsonPath("$.adPlacements[0].status").value("ACTIVE"))
                .andExpect(jsonPath("$.adPlacements[0].format").value("BANNER"))
                .andExpect(jsonPath("$.adPlacements[0].size").value("MEDIUM_RECTANGLE"))
                .andExpect(jsonPath("$.adPlacements[0].createdAt").value("2026-11-28T09:00:00Z"))

                .andExpect(jsonPath("$.adPlacements[1].publisherId").value(PUBLISHER_ID))
                .andExpect(jsonPath("$.adPlacements[1].placementId").value(102))
                .andExpect(jsonPath("$.adPlacements[1].placementName").value("본문 중간"))
                .andExpect(jsonPath("$.adPlacements[1].status").value("INACTIVE"))
                .andExpect(jsonPath("$.adPlacements[1].format").value("BANNER"))
                .andExpect(jsonPath("$.adPlacements[1].size").value("LEADERBOARD"))
                .andExpect(jsonPath("$.adPlacements[1].createdAt").value("2026-11-29T10:30:00Z"))
                .andExpect(jsonPath("$.adPlacements[1].updatedAt").value("2026-11-30T12:00:00Z"));

        verify(publisherService).getPublisherWithAdPlacementList(PUBLISHER_ID);
    }

    @Test
    @DisplayName("등록된 광고 지면이 없으면 빈 배열을 반환한다")
    void getPublisherWithEmptyAdPlacementList() throws Exception {
        // given
        when(publisherService.getPublisherWithAdPlacementList(PUBLISHER_ID))
                .thenReturn(detailModel(List.of()));

        // when & then
        mockMvc.perform(get("/api/v1/publishers/{publisherId}/ad-placements", PUBLISHER_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.publisherId").value(PUBLISHER_ID))
                .andExpect(jsonPath("$.adPlacements").isArray())
                .andExpect(jsonPath("$.adPlacements").isEmpty());
    }

    @Test
    @DisplayName("존재하지 않는 퍼블리셔의 광고 지면 조회 시 404와 메시지를 반환한다")
    void getPublisherWithAdPlacementListNotFound() throws Exception {
        // given
        when(publisherService.getPublisherWithAdPlacementList(999L))
                .thenThrow(new PublisherIdNotFoundException("존재하지 않는 퍼블리셔입니다."));

        // when & then
        mockMvc.perform(get("/api/v1/publishers/{publisherId}/ad-placements", 999L))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("존재하지 않는 퍼블리셔입니다."));
    }

    @Test
    @DisplayName("퍼블리셔 상태 변경 성공: 경로 ID와 본문 상태를 넘기고 200과 변경 결과를 반환한다")
    void updateStatus() throws Exception {
        // given
        when(publisherService.updateStatus(PUBLISHER_ID, "VERIFIED"))
                .thenReturn(responseModel(PUBLISHER_NAME, SITE_URL, "VERIFIED", new TreeSet<>(), new TreeSet<>()));

        // when & then
        mockMvc.perform(patch("/api/v1/admin/publishers/{publisherId}/status", PUBLISHER_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "status": "VERIFIED" }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("VERIFIED"))
                .andExpect(jsonPath("$.updatedAt").value("2026-11-30T12:00:00Z"));

        verify(publisherService).updateStatus(PUBLISHER_ID, "VERIFIED");
    }

    @Test
    @DisplayName("잘못된 퍼블리셔 상태값이면 400과 메시지를 반환한다")
    void updateStatusInvalid() throws Exception {
        // given
        when(publisherService.updateStatus(PUBLISHER_ID, "ACTIVE"))
                .thenThrow(new InvalidPublisherStatusException("잘못된 퍼블리셔 상태값입니다."));

        // when & then
        mockMvc.perform(patch("/api/v1/admin/publishers/{publisherId}/status", PUBLISHER_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "status": "ACTIVE" }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("잘못된 퍼블리셔 상태값입니다."));
    }

    @ParameterizedTest(name = "본문 {0}")
    @MethodSource("blankStatusBodies")
    @DisplayName("상태값이 비어 있으면 400을 반환하고 서비스를 호출하지 않는다")
    void updateStatusBlank(String body) throws Exception {
        // when & then
        mockMvc.perform(patch("/api/v1/admin/publishers/{publisherId}/status", PUBLISHER_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(publisherService);
    }

    static Stream<String> blankStatusBodies() {
        return Stream.of("{}", "{ \"status\": \"\" }", "{ \"status\": \"   \" }");
    }

    @Test
    @DisplayName("존재하지 않는 퍼블리셔의 상태 변경 시 404를 반환한다")
    void updateStatusNotFound() throws Exception {
        // given
        when(publisherService.updateStatus(999L, "VERIFIED"))
                .thenThrow(new PublisherIdNotFoundException("존재하지 않는 퍼블리셔입니다."));

        // when & then
        mockMvc.perform(patch("/api/v1/admin/publishers/{publisherId}/status", 999L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "status": "VERIFIED" }
                                """))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("차단 카테고리 변경 성공: 본문 목록을 넘기고 200과 변경 결과를 반환한다")
    void updateBlockedCategories() throws Exception {
        // given
        SortedSet<String> categories = sorted("ADULT", "GAMBLING");

        when(publisherService.updateBlockedCategories(PUBLISHER_ID, categories))
                .thenReturn(responseModel(PUBLISHER_NAME, SITE_URL, "VERIFIED", categories, new TreeSet<>()));

        // when & then
        mockMvc.perform(put("/api/v1/admin/publishers/{publisherId}/blocked-categories", PUBLISHER_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "blockedCategories": ["GAMBLING", "ADULT"] }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.topics[0]").value("GAME"))
                .andExpect(jsonPath("$.topics[1]").value("SPORTS"))
                .andExpect(jsonPath("$.blockedCategories[0]").value("ADULT"))
                .andExpect(jsonPath("$.blockedCategories[1]").value("GAMBLING"));

        verify(publisherService).updateBlockedCategories(PUBLISHER_ID, categories);
    }

    @Test
    @DisplayName("빈 배열로 차단 카테고리를 변경하면 빈 목록을 넘긴다")
    void updateBlockedCategoriesToEmpty() throws Exception {
        // given
        when(publisherService.updateBlockedCategories(PUBLISHER_ID, new TreeSet<>()))
                .thenReturn(responseModel(PUBLISHER_NAME, SITE_URL, "VERIFIED", new TreeSet<>(), new TreeSet<>()));

        // when & then
        mockMvc.perform(put("/api/v1/admin/publishers/{publisherId}/blocked-categories", PUBLISHER_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "blockedCategories": [] }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.blockedCategories").isEmpty());

        verify(publisherService).updateBlockedCategories(PUBLISHER_ID, new TreeSet<>());
    }

    @Test
    @DisplayName("차단 카테고리 필드가 없으면 400을 반환하고 서비스를 호출하지 않는다")
    void updateBlockedCategoriesMissing() throws Exception {
        // when & then
        mockMvc.perform(put("/api/v1/admin/publishers/{publisherId}/blocked-categories", PUBLISHER_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(publisherService);
    }

    @Test
    @DisplayName("잘못된 차단 카테고리면 400과 메시지를 반환한다")
    void updateBlockedCategoriesInvalid() throws Exception {
        // given
        when(publisherService.updateBlockedCategories(PUBLISHER_ID, sorted("CASINO")))
                .thenThrow(new InvalidBlockedCategoryException("잘못된 카테고리 값입니다."));

        // when & then
        mockMvc.perform(put("/api/v1/admin/publishers/{publisherId}/blocked-categories", PUBLISHER_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "blockedCategories": ["CASINO"] }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("잘못된 카테고리 값입니다."));
    }

    @Test
    @DisplayName("차단 도메인 변경 성공: 본문 목록을 넘기고 200과 변경 결과를 반환한다")
    void updateBlockedDomains() throws Exception {
        // given
        SortedSet<String> input = sorted("https://www.Rival.co.kr/shop", "competitor.com");
        SortedSet<String> normalized = sorted("competitor.com", "rival.co.kr");

        when(publisherService.updateBlockedDomains(PUBLISHER_ID, input))
                .thenReturn(responseModel(PUBLISHER_NAME, SITE_URL, "VERIFIED", new TreeSet<>(), normalized));

        // when & then
        mockMvc.perform(put("/api/v1/admin/publishers/{publisherId}/blocked-domains", PUBLISHER_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "blockedDomains": ["https://www.Rival.co.kr/shop", "competitor.com"] }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.blockedDomains[0]").value("competitor.com"))
                .andExpect(jsonPath("$.blockedDomains[1]").value("rival.co.kr"));

        verify(publisherService).updateBlockedDomains(PUBLISHER_ID, input);
    }

    @Test
    @DisplayName("차단 도메인 필드가 없으면 400을 반환하고 서비스를 호출하지 않는다")
    void updateBlockedDomainsMissing() throws Exception {
        // when & then
        mockMvc.perform(put("/api/v1/admin/publishers/{publisherId}/blocked-domains", PUBLISHER_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(publisherService);
    }

    @Test
    @DisplayName("읽을 수 없는 차단 도메인이면 400과 메시지를 반환한다")
    void updateBlockedDomainsInvalid() throws Exception {
        // given
        when(publisherService.updateBlockedDomains(PUBLISHER_ID, sorted("localhost")))
                .thenThrow(new InvalidBlockedDomainException("도메인으로 읽을 수 없는 값입니다."));

        // when & then
        mockMvc.perform(put("/api/v1/admin/publishers/{publisherId}/blocked-domains", PUBLISHER_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "blockedDomains": ["localhost"] }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("도메인으로 읽을 수 없는 값입니다."));
    }

    @Test
    @DisplayName("차단 도메인이 500개를 넘으면 400과 메시지를 반환한다")
    void updateBlockedDomainsTooMany() throws Exception {
        // given
        when(publisherService.updateBlockedDomains(PUBLISHER_ID, sorted("a.com")))
                .thenThrow(new BlockedDomainsExceededException("차단 도메인 제한은 500개가 최대입니다."));

        // when & then
        mockMvc.perform(put("/api/v1/admin/publishers/{publisherId}/blocked-domains", PUBLISHER_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "blockedDomains": ["a.com"] }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("차단 도메인 제한은 500개가 최대입니다."));
    }

    @Test
    @DisplayName("주제 변경 성공: 본문 주제를 넘기고 200과 변경 결과를 반환한다")
    void updateTopics() throws Exception {
        // given
        when(publisherService.updateTopics(PUBLISHER_ID, TOPICS))
                .thenReturn(responseModel(PUBLISHER_NAME, SITE_URL, "VERIFIED", new TreeSet<>(), new TreeSet<>()));

        // when & then
        mockMvc.perform(put("/api/v1/admin/publishers/{publisherId}/topics", PUBLISHER_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "topics": ["SPORTS", "GAME"] }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.topics[0]").value("GAME"))
                .andExpect(jsonPath("$.topics[1]").value("SPORTS"));

        verify(publisherService).updateTopics(PUBLISHER_ID, TOPICS);
    }

    static Stream<String> invalidTopicBodies() {
        return Stream.of("{}", "{ \"topics\": [] }", "{ \"topics\": [\"SPORTS\", \"GAME\", \"TECH\"] }");
    }

    @ParameterizedTest(name = "본문 {0}")
    @MethodSource("invalidTopicBodies")
    @DisplayName("주제 변경 시 주제가 없거나 3개면 400을 반환하고 서비스를 호출하지 않는다")
    void updateTopicsInvalidCount(String body) throws Exception {
        // when & then
        mockMvc.perform(put("/api/v1/admin/publishers/{publisherId}/topics", PUBLISHER_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(publisherService);
    }

    @Test
    @DisplayName("주제 변경 시 없는 주제면 400과 메시지를 반환한다")
    void updateTopicsInvalidValue() throws Exception {
        // given
        when(publisherService.updateTopics(PUBLISHER_ID, sorted("CASINO")))
                .thenThrow(new InvalidPublisherTopicException("잘못된 주제입니다."));

        // when & then
        mockMvc.perform(put("/api/v1/admin/publishers/{publisherId}/topics", PUBLISHER_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "topics": ["CASINO"] }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("잘못된 주제입니다."));
    }

    @Test
    @DisplayName("존재하지 않는 퍼블리셔의 주제 변경 시 404를 반환한다")
    void updateTopicsNotFound() throws Exception {
        // given
        when(publisherService.updateTopics(999L, TOPICS))
                .thenThrow(new PublisherIdNotFoundException("존재하지 않는 퍼블리셔입니다."));

        // when & then
        mockMvc.perform(put("/api/v1/admin/publishers/{publisherId}/topics", 999L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "topics": ["SPORTS", "GAME"] }
                                """))
                .andExpect(status().isNotFound());
    }

    private PublisherResponseModel responseModel(
            String publisherName,
            String siteUrl,
            String status,
            SortedSet<String> blockedCategories,
            SortedSet<String> blockedDomains
    ) {
        return new PublisherResponseModel(
                PUBLISHER_ID, publisherName, siteUrl, status, TOPICS, blockedCategories, blockedDomains, createdAt, updatedAt
        );
    }

    private PublisherDetailResponseModel detailModel(List<AdPlacementResponseModel> adPlacements) {
        return new PublisherDetailResponseModel(
                PUBLISHER_ID,
                PUBLISHER_NAME,
                SITE_URL,
                "VERIFIED",
                TOPICS,
                sorted("GAMBLING"),
                sorted("rival.com"),
                createdAt,
                updatedAt,
                adPlacements
        );
    }

    private static SortedSet<String> sorted(String... values) {
        return new TreeSet<>(List.of(values));
    }

    private static String requestBody(String publisherName, String siteUrl) {
        return """
                {
                    "publisherName": "%s",
                    "siteUrl": "%s",
                    "topics": ["SPORTS", "GAME"]
                }
                """.formatted(publisherName, siteUrl);
    }
}
