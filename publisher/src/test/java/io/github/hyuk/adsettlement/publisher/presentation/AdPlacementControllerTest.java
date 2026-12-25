package io.github.hyuk.adsettlement.publisher.presentation;

import io.github.hyuk.adsettlement.publisher.business.AdPlacementService;
import io.github.hyuk.adsettlement.publisher.business.model.AdPlacementDetailResponseModel;
import io.github.hyuk.adsettlement.publisher.business.model.AdPlacementResponseModel;
import io.github.hyuk.adsettlement.publisher.exception.AdPlacementNotFoundException;
import io.github.hyuk.adsettlement.publisher.exception.AdPlacementPublisherMismatchException;
import io.github.hyuk.adsettlement.publisher.exception.DuplicatePublisherIdAndPlacementNameException;
import io.github.hyuk.adsettlement.publisher.exception.InvalidAdPlacementImageSizeException;
import io.github.hyuk.adsettlement.publisher.exception.InvalidAdPlacementStatusException;
import io.github.hyuk.adsettlement.publisher.exception.PublisherIdNotFoundException;
import io.github.hyuk.adsettlement.publisher.presentation.advice.AdPlacementExceptionHandler;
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
import java.util.stream.Stream;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest
@Import({
        AdPlacementController.class,
        AdPlacementExceptionHandler.class,
        PublisherExceptionHandler.class
})
class AdPlacementControllerTest {
    private static final Long PUBLISHER_ID = 1L;
    private static final Long PLACEMENT_ID = 101L;
    private static final String PLACEMENT_NAME = "상단 배너";
    private static final String SIZE = "MEDIUM_RECTANGLE";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AdPlacementService adPlacementService;

    private Instant createdAt;
    private Instant updatedAt;

    @BeforeEach
    void setUp() {
        createdAt = Instant.parse("2026-11-28T09:00:00Z");
        updatedAt = Instant.parse("2026-11-30T12:00:00Z");
    }

    @Test
    @DisplayName("광고 지면 등록 성공: 본문의 이름과 크기, 경로의 퍼블리셔 ID를 제자리에 넘기고 201과 등록 결과를 반환한다")
    void register() throws Exception {
        // given
        when(adPlacementService.register(PLACEMENT_NAME, PUBLISHER_ID, SIZE))
                .thenReturn(responseModel(PLACEMENT_NAME, "ACTIVE", null));

        // when & then
        mockMvc.perform(post("/api/v1/publishers/{publisherId}/ad-placements", PUBLISHER_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody(PLACEMENT_NAME, SIZE)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.publisherId").value(PUBLISHER_ID))
                .andExpect(jsonPath("$.placementId").value(PLACEMENT_ID))
                .andExpect(jsonPath("$.placementName").value(PLACEMENT_NAME))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.format").value("BANNER"))
                .andExpect(jsonPath("$.size").value(SIZE))
                .andExpect(jsonPath("$.createdAt").value("2026-11-28T09:00:00Z"));

        verify(adPlacementService).register(PLACEMENT_NAME, PUBLISHER_ID, SIZE);
    }

    @Test
    @DisplayName("동일한 퍼블리셔 내에서 광고 지면 이름 중복 시 409와 메시지를 반환한다")
    void registerDuplicatePlacementName() throws Exception {
        // given
        when(adPlacementService.register(PLACEMENT_NAME, PUBLISHER_ID, SIZE))
                .thenThrow(new DuplicatePublisherIdAndPlacementNameException("이미 등록된 배너 위치입니다"));

        // when & then
        mockMvc.perform(post("/api/v1/publishers/{publisherId}/ad-placements", PUBLISHER_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody(PLACEMENT_NAME, SIZE)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("이미 등록된 배너 위치입니다"));
    }

    @Test
    @DisplayName("존재하지 않는 퍼블리셔 ID로 등록 시 404와 메시지를 반환한다")
    void registerPublisherNotFound() throws Exception {
        // given
        when(adPlacementService.register(PLACEMENT_NAME, 999L, SIZE))
                .thenThrow(new PublisherIdNotFoundException("존재하지 않는 퍼블리셔입니다."));

        // when & then
        mockMvc.perform(post("/api/v1/publishers/{publisherId}/ad-placements", 999L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody(PLACEMENT_NAME, SIZE)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("존재하지 않는 퍼블리셔입니다."));
    }

    @Test
    @DisplayName("잘못된 지면 크기면 400과 메시지를 반환한다")
    void registerInvalidSize() throws Exception {
        // given
        when(adPlacementService.register(PLACEMENT_NAME, PUBLISHER_ID, "HUGE"))
                .thenThrow(new InvalidAdPlacementImageSizeException("잘못된 광고 지면 사이즈입니다."));

        // when & then
        mockMvc.perform(post("/api/v1/publishers/{publisherId}/ad-placements", PUBLISHER_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody(PLACEMENT_NAME, "HUGE")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("잘못된 광고 지면 사이즈입니다."));
    }

    static Stream<Arguments> invalidRequests() {
        return Stream.of(
                Arguments.of("지면 이름이 빈 문자열", requestBody("", SIZE)),
                Arguments.of("지면 이름이 공백만", requestBody("   ", SIZE)),
                Arguments.of("지면 이름이 100자 초과", requestBody("가".repeat(101), SIZE)),
                Arguments.of("지면 크기가 빈 문자열", requestBody(PLACEMENT_NAME, "")),
                Arguments.of("지면 이름 필드 누락", """
                        { "size": "MEDIUM_RECTANGLE" }
                        """),
                Arguments.of("지면 크기 필드 누락", """
                        { "placementName": "상단 배너" }
                        """)
        );
    }

    @ParameterizedTest(name = "{0}이면 400")
    @MethodSource("invalidRequests")
    @DisplayName("요청 값 검증에 실패하면 400을 반환하고 서비스를 호출하지 않는다")
    void registerInvalidRequest(String description, String body) throws Exception {
        // when & then
        mockMvc.perform(post("/api/v1/publishers/{publisherId}/ad-placements", PUBLISHER_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(adPlacementService);
    }

    @Test
    @DisplayName("지면 이름 100자는 경계값이라 등록된다")
    void registerMaxLength() throws Exception {
        // given
        String maxName = "가".repeat(100);

        when(adPlacementService.register(maxName, PUBLISHER_ID, SIZE))
                .thenReturn(responseModel(maxName, "ACTIVE", null));

        // when & then
        mockMvc.perform(post("/api/v1/publishers/{publisherId}/ad-placements", PUBLISHER_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody(maxName, SIZE)))
                .andExpect(status().isCreated());

        verify(adPlacementService).register(maxName, PUBLISHER_ID, SIZE);
    }

    @Test
    @DisplayName("광고 지면 단건 조회 성공: 경로의 지면 ID로 조회하고 200과 지면·퍼블리셔 정보를 반환한다")
    void getAdPlacement() throws Exception {
        // given
        when(adPlacementService.getAdPlacement(PLACEMENT_ID, PUBLISHER_ID))
                .thenReturn(new AdPlacementDetailResponseModel(
                        PUBLISHER_ID,
                        PLACEMENT_ID,
                        "테스트 뉴스",
                        "https://test.com",
                        PLACEMENT_NAME,
                        "ACTIVE",
                        "BANNER",
                        SIZE,
                        createdAt,
                        updatedAt
                ));

        // when & then
        mockMvc.perform(get("/api/v1/ad-placements/{placementId}", PLACEMENT_ID)
                        .requestAttr("publisherId", PUBLISHER_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.publisherId").value(PUBLISHER_ID))
                .andExpect(jsonPath("$.placementId").value(PLACEMENT_ID))
                .andExpect(jsonPath("$.publisherName").value("테스트 뉴스"))
                .andExpect(jsonPath("$.siteUrl").value("https://test.com"))
                .andExpect(jsonPath("$.placementName").value(PLACEMENT_NAME))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.format").value("BANNER"))
                .andExpect(jsonPath("$.size").value(SIZE))
                .andExpect(jsonPath("$.createdAt").value("2026-11-28T09:00:00Z"))
                .andExpect(jsonPath("$.updatedAt").value("2026-11-30T12:00:00Z"));

        verify(adPlacementService).getAdPlacement(PLACEMENT_ID, PUBLISHER_ID);
    }

    @Test
    @DisplayName("존재하지 않는 광고 지면 조회 시 404와 메시지를 반환한다")
    void getAdPlacementNotFound() throws Exception {
        // given
        when(adPlacementService.getAdPlacement(999L, PUBLISHER_ID))
                .thenThrow(new AdPlacementNotFoundException("존재하지 않는 배너 번호입니다"));

        // when & then
        mockMvc.perform(get("/api/v1/ad-placements/{placementId}", 999L)
                        .requestAttr("publisherId", PUBLISHER_ID))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("존재하지 않는 배너 번호입니다"));
    }

    @Test
    @DisplayName("남의 광고 지면을 조회하면 403을 반환한다")
    void getOtherPublishersAdPlacement() throws Exception {
        // given
        when(adPlacementService.getAdPlacement(PLACEMENT_ID, 2L))
                .thenThrow(new AdPlacementPublisherMismatchException("해당 퍼블리셔의 지면이 아닙니다."));

        // when & then
        mockMvc.perform(get("/api/v1/ad-placements/{placementId}", PLACEMENT_ID)
                        .requestAttr("publisherId", 2L))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("해당 퍼블리셔의 지면이 아닙니다."));
    }

    @Test
    @DisplayName("광고 지면 상태 변경 성공: 경로 ID와 본문 상태를 넘기고 200과 변경 결과를 반환한다")
    void updateStatus() throws Exception {
        // given
        when(adPlacementService.updateStatus(PLACEMENT_ID, "INACTIVE"))
                .thenReturn(responseModel(PLACEMENT_NAME, "INACTIVE", updatedAt));

        // when & then
        mockMvc.perform(patch("/api/v1/admin/ad-placements/{placementId}/status", PLACEMENT_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "status": "INACTIVE" }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.placementId").value(PLACEMENT_ID))
                .andExpect(jsonPath("$.status").value("INACTIVE"))
                .andExpect(jsonPath("$.updatedAt").value("2026-11-30T12:00:00Z"));

        verify(adPlacementService).updateStatus(PLACEMENT_ID, "INACTIVE");
    }

    @Test
    @DisplayName("잘못된 광고 지면 상태값이면 400과 메시지를 반환한다")
    void updateStatusInvalid() throws Exception {
        // given
        when(adPlacementService.updateStatus(PLACEMENT_ID, "PAUSED"))
                .thenThrow(new InvalidAdPlacementStatusException("잘못된 광고 지면 상태값입니다."));

        // when & then
        mockMvc.perform(patch("/api/v1/admin/ad-placements/{placementId}/status", PLACEMENT_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "status": "PAUSED" }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("잘못된 광고 지면 상태값입니다."));
    }

    @Test
    @DisplayName("상태값이 없으면 400을 반환하고 서비스를 호출하지 않는다")
    void updateStatusBlank() throws Exception {
        // when & then
        mockMvc.perform(patch("/api/v1/admin/ad-placements/{placementId}/status", PLACEMENT_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(adPlacementService);
    }

    @Test
    @DisplayName("존재하지 않는 광고 지면의 상태 변경 시 404를 반환한다")
    void updateStatusNotFound() throws Exception {
        // given
        when(adPlacementService.updateStatus(999L, "INACTIVE"))
                .thenThrow(new AdPlacementNotFoundException("존재하지 않는 배너 번호입니다"));

        // when & then
        mockMvc.perform(patch("/api/v1/admin/ad-placements/{placementId}/status", 999L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "status": "INACTIVE" }
                                """))
                .andExpect(status().isNotFound());
    }

    private AdPlacementResponseModel responseModel(String placementName, String status, Instant updatedAt) {
        return new AdPlacementResponseModel(
                PUBLISHER_ID, PLACEMENT_ID, placementName, status, "BANNER", SIZE, createdAt, updatedAt
        );
    }

    private static String requestBody(String placementName, String size) {
        return """
                {
                    "placementName": "%s",
                    "size": "%s"
                }
                """.formatted(placementName, size);
    }
}
