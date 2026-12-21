package io.github.hyuk.adsettlement.advertising.presentation;

import io.github.hyuk.adsettlement.advertising.business.AdvertisementService;
import io.github.hyuk.adsettlement.advertising.business.model.AdvertisementDetailResponseModel;
import io.github.hyuk.adsettlement.advertising.business.model.AdvertisementResponseModel;
import io.github.hyuk.adsettlement.advertising.business.model.CreativeResponseModel;
import io.github.hyuk.adsettlement.advertising.exception.AdvertisementNotBannedException;
import io.github.hyuk.adsettlement.advertising.exception.AdvertisementNotFoundException;
import io.github.hyuk.adsettlement.advertising.exception.AdvertisementNotPausedException;
import io.github.hyuk.adsettlement.advertising.exception.AdvertisementOwnerMismatchException;
import io.github.hyuk.adsettlement.advertising.exception.AdvertiserBlockedException;
import io.github.hyuk.adsettlement.advertising.exception.DuplicateAdvertisementNameException;
import io.github.hyuk.adsettlement.advertising.exception.InvalidAdvertisementCategoryException;
import io.github.hyuk.adsettlement.advertising.exception.InvalidAdvertisementStatusException;
import io.github.hyuk.adsettlement.advertising.exception.InvalidAdvertisementTopicException;
import io.github.hyuk.adsettlement.advertising.exception.InvalidAdvertisementTypeException;
import io.github.hyuk.adsettlement.advertising.exception.InvalidAverageDailyBudgetException;
import io.github.hyuk.adsettlement.advertising.presentation.advice.AdvertisementExceptionHandler;
import io.github.hyuk.adsettlement.advertising.presentation.advice.AdvertiserExceptionHandler;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.SortedSet;
import java.util.TreeSet;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest
@Import({
        AdvertisementController.class,
        AdvertisementExceptionHandler.class,
        AdvertiserExceptionHandler.class
})
class AdvertisementControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AdvertisementService advertisementService;

    private static final SortedSet<String> TOPICS = new TreeSet<>(List.of("GAME", "SPORTS"));
    private static final SortedSet<String> CATEGORIES = new TreeSet<>(List.of("ALCOHOL"));

    @Test
    @DisplayName("광고 등록 성공 시 201 Created 반환, 요청 값을 그대로 서비스에 넘긴다")
    void register() throws Exception {
        AdvertisementResponseModel response = new AdvertisementResponseModel(
                1L,
                1L,
                "V",
                BigDecimal.valueOf(1_000_000),
                BigDecimal.valueOf(50_000),
                BigDecimal.valueOf(100),
                BigDecimal.valueOf(10_000),
                "ACTIVE",
                "PURCHASE",
                Instant.parse("2026-11-28T09:00:00Z"),
                Instant.parse("2026-11-29T09:00:00Z"),
                Instant.parse("2026-12-29T09:00:00Z"),
                "https://shop.example.com/product",
                TOPICS,
                CATEGORIES
        );

        whenRegister().thenReturn(response);

        mockMvc.perform(post("/api/v1/advertisements")
                        .requestAttr("advertiserId", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validAdvertisementRequestJson()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.advertisementId").value(1))
                .andExpect(jsonPath("$.advertiserId").value(1))
                .andExpect(jsonPath("$.advertisementName").value("V"))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.advertisementType").value("PURCHASE"))
                .andExpect(jsonPath("$.createdAt").exists())
                .andExpect(jsonPath("$.startedAt").exists())
                .andExpect(jsonPath("$.expiredAt").exists())
                .andExpect(jsonPath("$.landingUrl").value("https://shop.example.com/product"))
                .andExpect(jsonPath("$.averageDailyBudget").value(50_000))
                .andExpect(jsonPath("$.topics[0]").value("GAME"))
                .andExpect(jsonPath("$.topics[1]").value("SPORTS"))
                .andExpect(jsonPath("$.categories[0]").value("ALCOHOL"));

        verify(advertisementService).register(
                eq(1L),
                eq("V"),
                argThat(amount -> amount.compareTo(BigDecimal.valueOf(1_000_000)) == 0),
                argThat(amount -> amount.compareTo(BigDecimal.valueOf(50_000)) == 0),
                argThat(price -> price.compareTo(BigDecimal.valueOf(100)) == 0),
                argThat(price -> price.compareTo(BigDecimal.valueOf(10_000)) == 0),
                eq("ACTIVE"),
                eq("PURCHASE"),
                eq(Instant.parse("2026-11-29T09:00:00Z")),
                eq(Instant.parse("2026-12-29T09:00:00Z")),
                eq("https://shop.example.com/product"),
                eq(TOPICS),
                eq(CATEGORIES)
        );
    }

    @Test
    @DisplayName("잘못된 광고 상태값이면 400 Bad Request 반환")
    void registerWithInvalidStatus() throws Exception {
        whenRegister().thenThrow(new InvalidAdvertisementStatusException("잘못된 광고 상태값입니다."));

        mockMvc.perform(post("/api/v1/advertisements")
                        .requestAttr("advertiserId", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validAdvertisementRequestJson()
                                .replace("\"status\": \"ACTIVE\"", "\"status\": \"INVALID\"")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("잘못된 광고 상태값입니다."));
    }

    @Test
    @DisplayName("잘못된 광고 타입이면 400 Bad Request 반환")
    void registerWithInvalidType() throws Exception {
        whenRegister().thenThrow(new InvalidAdvertisementTypeException("잘못된 광고 타입입니다."));

        mockMvc.perform(post("/api/v1/advertisements")
                        .requestAttr("advertiserId", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validAdvertisementRequestJson()
                                .replace("\"advertisementType\": \"PURCHASE\"", "\"advertisementType\": \"INVALID\"")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("잘못된 광고 타입입니다."));
    }

    @Test
    @DisplayName("잘못된 광고 카테고리면 400 Bad Request 반환")
    void registerWithInvalidCategory() throws Exception {
        whenRegister().thenThrow(new InvalidAdvertisementCategoryException("잘못된 광고 카테고리입니다."));

        mockMvc.perform(post("/api/v1/advertisements")
                        .requestAttr("advertiserId", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validAdvertisementRequestJson()
                                .replace("\"categories\": [\"ALCOHOL\"]", "\"categories\": [\"FASHION\"]")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("잘못된 광고 카테고리입니다."));
    }

    @Test
    @DisplayName("카테고리가 빈 목록이면 일반 광고로 등록 요청을 넘긴다")
    void registerWithEmptyCategories() throws Exception {
        whenRegister().thenReturn(new AdvertisementResponseModel(
                1L, 1L, "V",
                BigDecimal.valueOf(1_000_000), BigDecimal.valueOf(50_000), BigDecimal.valueOf(100), BigDecimal.valueOf(10_000),
                "ACTIVE", "PURCHASE",
                Instant.parse("2026-11-28T09:00:00Z"),
                Instant.parse("2026-11-29T09:00:00Z"),
                Instant.parse("2026-12-29T09:00:00Z"),
                "https://shop.example.com/product",
                TOPICS,
                new TreeSet<>()
        ));

        mockMvc.perform(post("/api/v1/advertisements")
                        .requestAttr("advertiserId", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validAdvertisementRequestJson()
                                .replace("\"categories\": [\"ALCOHOL\"]", "\"categories\": []")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.categories").isEmpty());

        verify(advertisementService).register(
                any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any(),
                eq(new TreeSet<String>())
        );
    }

    @Test
    @DisplayName("카테고리 누락 시 400 Bad Request 반환")
    void registerWithoutCategories() throws Exception {
        String request = validAdvertisementRequestJson()
                .replace(",\n    \"categories\": [\"ALCOHOL\"]", "");

        assertBadRequest(request);
    }

    @Test
    @DisplayName("중복된 광고 이름으로 등록하면 409 Conflict 반환")
    void registerWithDuplicateAdvertisementName() throws Exception {
        whenRegister().thenThrow(new DuplicateAdvertisementNameException("이미 등록된 광고입니다."));

        mockMvc.perform(post("/api/v1/advertisements")
                        .requestAttr("advertiserId", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validAdvertisementRequestJson()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("이미 등록된 광고입니다."));
    }

    @Test
    @DisplayName("광고 단건 조회 시 카테고리와 소재 목록을 함께 반환")
    void getAdvertisement() throws Exception {
        Instant createdAt = Instant.parse("2026-11-28T09:00:00Z");
        Instant startedAt = Instant.parse("2026-12-01T00:00:00Z");
        Instant expiredAt = Instant.parse("2026-12-31T23:59:59Z");

        AdvertisementDetailResponseModel response = new AdvertisementDetailResponseModel(
                10L,
                1L,
                "A",
                "A 광고",
                BigDecimal.valueOf(1_000_000),
                BigDecimal.valueOf(50_000),
                BigDecimal.valueOf(1_000),
                BigDecimal.valueOf(5_000),
                "ACTIVE",
                "PURCHASE",
                createdAt,
                startedAt,
                expiredAt,
                "https://shop.example.com/product/10",
                TOPICS,
                CATEGORIES,
                List.of(new CreativeResponseModel(
                        100L, 10L, "BANNER", "MEDIUM_RECTANGLE", "https://cdn.example.com/a.png", createdAt
                ))
        );

        when(advertisementService.getAdvertisement(10L, 1L)).thenReturn(response);

        mockMvc.perform(get("/api/v1/advertisements/{advertisementId}", 10L)
                        .requestAttr("advertiserId", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.advertisementId").value(10))
                .andExpect(jsonPath("$.advertiserId").value(1))
                .andExpect(jsonPath("$.advertiserName").value("A"))
                .andExpect(jsonPath("$.advertisementName").value("A 광고"))
                .andExpect(jsonPath("$.budgetAmount").value(1_000_000))
                .andExpect(jsonPath("$.impressionPrice").value(1_000))
                .andExpect(jsonPath("$.conversionPrice").value(5_000))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.advertisementType").value("PURCHASE"))
                .andExpect(jsonPath("$.createdAt").exists())
                .andExpect(jsonPath("$.startedAt").exists())
                .andExpect(jsonPath("$.expiredAt").exists())
                .andExpect(jsonPath("$.landingUrl").value("https://shop.example.com/product/10"))
                .andExpect(jsonPath("$.averageDailyBudget").value(50_000))
                .andExpect(jsonPath("$.topics[0]").value("GAME"))
                .andExpect(jsonPath("$.topics[1]").value("SPORTS"))
                .andExpect(jsonPath("$.categories[0]").value("ALCOHOL"))
                .andExpect(jsonPath("$.creatives.length()").value(1))
                .andExpect(jsonPath("$.creatives[0].creativeId").value(100))
                .andExpect(jsonPath("$.creatives[0].format").value("BANNER"))
                .andExpect(jsonPath("$.creatives[0].size").value("MEDIUM_RECTANGLE"))
                .andExpect(jsonPath("$.creatives[0].imageUrl").value("https://cdn.example.com/a.png"));

        verify(advertisementService).getAdvertisement(10L, 1L);
    }

    @Test
    @DisplayName("존재하지 않는 광고 조회 시 404 반환")
    void getAdvertisementNotFound() throws Exception {
        when(advertisementService.getAdvertisement(999L, 1L))
                .thenThrow(new AdvertisementNotFoundException("존재하지 않는 광고입니다. advertisementId=999"));

        mockMvc.perform(get("/api/v1/advertisements/{advertisementId}", 999L)
                        .requestAttr("advertiserId", 1L))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("존재하지 않는 광고입니다. advertisementId=999"));

        verify(advertisementService).getAdvertisement(999L, 1L);
    }

    @Test
    @DisplayName("광고 타입 누락 시 400 Bad Request 반환")
    void registerWithoutAdvertisementType() throws Exception {
        String request = validAdvertisementRequestJson()
                .replace("\"advertisementType\": \"PURCHASE\",\n", "");

        assertBadRequest(request);
    }

    @Test
    @DisplayName("광고 상태 누락 시 400 Bad Request 반환")
    void registerWithoutStatus() throws Exception {
        String request = validAdvertisementRequestJson()
                .replace("\"status\": \"ACTIVE\",\n", "");

        assertBadRequest(request);
    }

    @Test
    @DisplayName("랜딩 URL 누락 시 400 Bad Request 반환")
    void registerWithoutLandingUrl() throws Exception {
        String request = validAdvertisementRequestJson()
                .replace("    \"landingUrl\": \"https://shop.example.com/product\",\n", "");

        assertBadRequest(request);
    }

    @Test
    @DisplayName("예산이 0이면 400 Bad Request 반환")
    void registerWithZeroBudgetAmount() throws Exception {
        String request = validAdvertisementRequestJson()
                .replace("\"budgetAmount\": 1000000", "\"budgetAmount\": 0");

        assertBadRequest(request);
    }

    @Test
    @DisplayName("노출 단가가 0이면 400 Bad Request 반환")
    void registerWithZeroImpressionPrice() throws Exception {
        String request = validAdvertisementRequestJson()
                .replace("\"impressionPrice\": 100", "\"impressionPrice\": 0");

        assertBadRequest(request);
    }

    @Test
    @DisplayName("전환 단가가 0이면 400 Bad Request 반환")
    void registerWithZeroConversionPrice() throws Exception {
        String request = validAdvertisementRequestJson()
                .replace("\"conversionPrice\": 10000", "\"conversionPrice\": 0");

        assertBadRequest(request);
    }

    @Test
    @DisplayName("광고 시작 시각이 종료 시각보다 늦으면 400 Bad Request 반환")
    void registerWithInvalidPeriod() throws Exception {
        String request = validAdvertisementRequestJson()
                .replace(
                        "\"startedAt\": \"2026-11-29T09:00:00Z\"",
                        "\"startedAt\": \"2026-12-30T09:00:00Z\""
                );

        assertBadRequest(request);
    }

    @ParameterizedTest(name = "topics {0}")
    @ValueSource(strings = {"null", "[]", "[\"SPORTS\", \"GAME\", \"TECH\"]"})
    @DisplayName("주제가 없거나 0개, 3개면 400 Bad Request 반환")
    void registerWithInvalidTopicCount(String topics) throws Exception {
        assertBadRequest(validAdvertisementRequestJson()
                .replace("\"topics\": [\"SPORTS\", \"GAME\"]", "\"topics\": " + topics));
    }

    @ParameterizedTest(name = "averageDailyBudget {0}")
    @ValueSource(strings = {"null", "0", "-1", "50000.5"})
    @DisplayName("평균 일일예산이 없거나 양의 정수가 아니면 400 Bad Request 반환")
    void registerWithInvalidAverageDailyBudget(String averageDailyBudget) throws Exception {
        assertBadRequest(validAdvertisementRequestJson()
                .replace("\"averageDailyBudget\": 50000", "\"averageDailyBudget\": " + averageDailyBudget));
    }

    @Test
    @DisplayName("없는 주제면 400과 메시지를 반환")
    void registerWithUnknownTopic() throws Exception {
        whenRegister().thenThrow(new InvalidAdvertisementTopicException("잘못된 광고 주제입니다."));

        mockMvc.perform(post("/api/v1/advertisements")
                        .requestAttr("advertiserId", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validAdvertisementRequestJson()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("잘못된 광고 주제입니다."));
    }

    @Test
    @DisplayName("평균 일일예산이 전환 단가보다 작으면 400과 메시지를 반환")
    void registerWithTooSmallAverageDailyBudget() throws Exception {
        whenRegister().thenThrow(new InvalidAverageDailyBudgetException("평균 일일예산은 전환 단가 이상이어야 합니다."));

        mockMvc.perform(post("/api/v1/advertisements")
                        .requestAttr("advertiserId", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validAdvertisementRequestJson()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("평균 일일예산은 전환 단가 이상이어야 합니다."));
    }

    @Test
    @DisplayName("차단된 광고주면 409와 메시지를 반환")
    void registerWithBlockedAdvertiser() throws Exception {
        whenRegister().thenThrow(new AdvertiserBlockedException("차단된 광고주입니다."));

        mockMvc.perform(post("/api/v1/advertisements")
                        .requestAttr("advertiserId", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validAdvertisementRequestJson()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("차단된 광고주입니다."));
    }

    @Test
    @DisplayName("광고 중지, 해제, 재개 성공 시 204 No Content 반환")
    void changeStatus() throws Exception {
        mockMvc.perform(post("/api/v1/admin/advertisements/{advertisementId}/ban", 10L))
                .andExpect(status().isNoContent());
        mockMvc.perform(post("/api/v1/admin/advertisements/{advertisementId}/unban", 11L))
                .andExpect(status().isNoContent());
        mockMvc.perform(post("/api/v1/advertisements/{advertisementId}/resume", 12L)
                        .requestAttr("advertiserId", 1L))
                .andExpect(status().isNoContent());

        verify(advertisementService).banAdvertisement(10L);
        verify(advertisementService).unbanAdvertisement(11L);
        verify(advertisementService).resumeAdvertisement(12L, 1L);
    }

    @Test
    @DisplayName("없는 광고를 중지하면 404, 바꿀 수 없는 상태에서 해제나 재개하면 409 반환")
    void changeStatusRejected() throws Exception {
        doThrow(new AdvertisementNotFoundException("존재하지 않는 광고입니다."))
                .when(advertisementService).banAdvertisement(999L);
        doThrow(new AdvertisementNotBannedException("약관 위반으로 중지된 광고가 아닙니다."))
                .when(advertisementService).unbanAdvertisement(10L);
        doThrow(new AdvertisementNotPausedException("일시 중지된 광고가 아닙니다."))
                .when(advertisementService).resumeAdvertisement(10L, 1L);

        mockMvc.perform(post("/api/v1/admin/advertisements/{advertisementId}/ban", 999L))
                .andExpect(status().isNotFound());
        mockMvc.perform(post("/api/v1/admin/advertisements/{advertisementId}/unban", 10L))
                .andExpect(status().isConflict());
        mockMvc.perform(post("/api/v1/advertisements/{advertisementId}/resume", 10L)
                        .requestAttr("advertiserId", 1L))
                .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("남의 광고를 조회하거나 재개하면 403 반환")
    void accessOtherAdvertisersAdvertisement() throws Exception {
        when(advertisementService.getAdvertisement(10L, 2L))
                .thenThrow(new AdvertisementOwnerMismatchException("해당 광고주의 광고가 아닙니다."));
        doThrow(new AdvertisementOwnerMismatchException("해당 광고주의 광고가 아닙니다."))
                .when(advertisementService).resumeAdvertisement(10L, 2L);

        mockMvc.perform(get("/api/v1/advertisements/{advertisementId}", 10L)
                        .requestAttr("advertiserId", 2L))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("해당 광고주의 광고가 아닙니다."));
        mockMvc.perform(post("/api/v1/advertisements/{advertisementId}/resume", 10L)
                        .requestAttr("advertiserId", 2L))
                .andExpect(status().isForbidden());
    }

    private org.mockito.stubbing.OngoingStubbing<AdvertisementResponseModel> whenRegister() {
        return when(advertisementService.register(
                any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any()
        ));
    }

    private String validAdvertisementRequestJson() {
        return """
                {
                    "advertisementName": "V",
                    "budgetAmount": 1000000,
                    "averageDailyBudget": 50000,
                    "impressionPrice": 100,
                    "conversionPrice": 10000,
                    "status": "ACTIVE",
                    "advertisementType": "PURCHASE",
                    "startedAt": "2026-11-29T09:00:00Z",
                    "expiredAt": "2026-12-29T09:00:00Z",
                    "landingUrl": "https://shop.example.com/product",
                    "topics": ["SPORTS", "GAME"],
                    "categories": ["ALCOHOL"]
                }
                """;
    }

    private void assertBadRequest(String request) throws Exception {
        mockMvc.perform(post("/api/v1/advertisements")
                        .requestAttr("advertiserId", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isBadRequest());

        verify(advertisementService, never()).register(
                any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any()
        );
    }
}
