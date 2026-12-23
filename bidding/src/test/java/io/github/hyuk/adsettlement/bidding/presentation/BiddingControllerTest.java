package io.github.hyuk.adsettlement.bidding.presentation;

import io.github.hyuk.adsettlement.bidding.business.BiddingService;
import io.github.hyuk.adsettlement.bidding.business.model.AdvertisementCandidate;
import io.github.hyuk.adsettlement.bidding.business.model.AdvertisementSelectionResult;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.TreeSet;
import java.util.UUID;

import static org.mockito.Mockito.*;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(BiddingController.class)
@DisplayName("비딩 컨트롤러 테스트")
class BiddingControllerTest {
    private static final String ORIGIN = "https://test.com";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private BiddingService biddingService;

    @Test
    @DisplayName("광고 요청 시 선정된 광고 정보와 선정 ID를 반환한다")
    void requestAdvertisementSuccess() throws Exception {
        // given
        UUID adSelectionId = UUID.fromString(
                "550e8400-e29b-41d4-a716-446655440000"
        );

        AdvertisementCandidate candidate = createCandidate();

        AdvertisementSelectionResult selectionResult =
                new AdvertisementSelectionResult(
                        adSelectionId,
                        candidate
                );

        when(biddingService.requestAdvertisements(1L, 10L, null, ORIGIN))
                .thenReturn(Optional.of(selectionResult));

        // when & then
        mockMvc.perform(post("/api/v1/bidding/requests")
                        .header("Origin", ORIGIN)
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                    "publisherId": 1,
                                    "placementId": 10
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(APPLICATION_JSON))
                .andExpect(jsonPath("$.adSelectionId")
                        .value(adSelectionId.toString()))
                .andExpect(jsonPath("$.advertisementId").value(100L))
                .andExpect(jsonPath("$.advertiserId").value(1L))
                .andExpect(jsonPath("$.advertisementName").value("테스트 광고"))
                .andExpect(jsonPath("$.budgetAmount").value(100000))
                .andExpect(jsonPath("$.impressionPrice").value(100))
                .andExpect(jsonPath("$.conversionPrice").value(10000))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.advertisementType").value("PURCHASE"))
                .andExpect(jsonPath("$.landingUrl")
                        .value("https://shop.example.com/product/1"));

        verify(biddingService).requestAdvertisements(1L, 10L, null, ORIGIN);
    }

    @Test
    @DisplayName("광고 후보가 없으면 204 No Content를 반환한다")
    void requestAdvertisementNoContent() throws Exception {
        // given
        when(biddingService.requestAdvertisements(1L, 10L, null, ORIGIN))
                .thenReturn(Optional.empty());

        // when & then
        mockMvc.perform(post("/api/v1/bidding/requests")
                        .header("Origin", ORIGIN)
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                    "publisherId": 1,
                                    "placementId": 10
                                }
                                """))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        verify(biddingService).requestAdvertisements(1L, 10L, null, ORIGIN);
    }

    @Test
    @DisplayName("Origin 헤더가 없으면 null로 서비스에 넘긴다")
    void requestAdvertisementWithoutOrigin() throws Exception {
        // given
        when(biddingService.requestAdvertisements(1L, 10L, null, null))
                .thenReturn(Optional.empty());

        // when & then
        mockMvc.perform(post("/api/v1/bidding/requests")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                    "publisherId": 1,
                                    "placementId": 10
                                }
                                """))
                .andExpect(status().isNoContent());

        verify(biddingService).requestAdvertisements(1L, 10L, null, null);
    }

    @Test
    @DisplayName("visitorId가 있으면 서비스에 넘긴다")
    void requestAdvertisementWithVisitorId() throws Exception {
        // given
        UUID visitorId = UUID.randomUUID();

        when(biddingService.requestAdvertisements(1L, 10L, visitorId, ORIGIN))
                .thenReturn(Optional.empty());

        // when & then
        mockMvc.perform(post("/api/v1/bidding/requests")
                        .header("Origin", ORIGIN)
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                    "publisherId": 1,
                                    "placementId": 10,
                                    "visitorId": "%s"
                                }
                                """.formatted(visitorId)))
                .andExpect(status().isNoContent());

        verify(biddingService).requestAdvertisements(1L, 10L, visitorId, ORIGIN);
    }

    @Test
    @DisplayName("퍼블리셔 ID가 null이면 400 Bad Request를 반환한다")
    void requestAdvertisementPublisherIdNull() throws Exception {
        // when & then
        mockMvc.perform(post("/api/v1/bidding/requests")
                        .header("Origin", ORIGIN)
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                    "publisherId": null,
                                    "placementId": 10
                                }
                                """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(biddingService);
    }

    @Test
    @DisplayName("광고 지면 ID가 0이면 400 Bad Request를 반환한다")
    void requestAdvertisementPlacementIdZero() throws Exception {
        // when & then
        mockMvc.perform(post("/api/v1/bidding/requests")
                        .header("Origin", ORIGIN)
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                    "publisherId": 1,
                                    "placementId": 0
                                }
                                """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(biddingService);
    }

    private AdvertisementCandidate createCandidate() {
        return new AdvertisementCandidate(
                100L,
                1L,
                "테스트 광고",
                BigDecimal.valueOf(100000),
                BigDecimal.valueOf(100),
                BigDecimal.valueOf(10000),
                "ACTIVE",
                "PURCHASE",
                Instant.parse("2026-11-30T00:00:00Z"),
                Instant.parse("2026-11-01T00:00:00Z"),
                Instant.parse("2026-12-31T23:59:59Z"),
                "https://shop.example.com/product/1",
                new TreeSet<>(List.of("GENERAL")),
                BigDecimal.valueOf(50000),
                List.of(new AdvertisementCandidate.CreativeInfo(1L, "LEADERBOARD", "https://cdn.example.com/1.png"))
        );
    }
}