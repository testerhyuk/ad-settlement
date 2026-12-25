package io.github.hyuk.adsettlement.advertising.presentation;

import io.github.hyuk.adsettlement.advertising.business.AdvertiserService;
import io.github.hyuk.adsettlement.advertising.exception.AdvertiserNotFoundException;
import io.github.hyuk.adsettlement.advertising.presentation.advice.AdvertiserExceptionHandler;
import io.github.hyuk.adsettlement.advertising.business.model.AdvertisementResponseModel;
import io.github.hyuk.adsettlement.advertising.business.model.AdvertiserDetailResponseModel;
import io.github.hyuk.adsettlement.advertising.business.model.AdvertiserResponseModel;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.TreeSet;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest
@Import({
        AdvertiserController.class,
        AdvertiserExceptionHandler.class
})
class AdvertiserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AdvertiserService advertiserService;

    @Test
    @DisplayName("광고주 단건 조회 성공")
    void getAdvertiser() throws Exception {
        // given
        Instant createdAt = Instant.parse("2026-11-28T09:00:00Z");

        AdvertiserResponseModel response = new AdvertiserResponseModel(
                1L,
                "A",
                "1234567890",
                "ACTIVE",
                createdAt
        );

        when(advertiserService.getAdvertiser(1L))
                .thenReturn(response);

        // when & then
        mockMvc.perform(get("/api/v1/advertisers/{advertiserId}", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.advertiserId").value(1))
                .andExpect(jsonPath("$.advertiserName").value("A"))
                .andExpect(jsonPath("$.businessRegistrationNumber").value("1234567890"))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.createdAt").exists());

        verify(advertiserService).getAdvertiser(1L);
    }

    @Test
    @DisplayName("존재하지 않는 광고주 조회 시 404 반환")
    void getAdvertiserNotFound() throws Exception {
        // given
        when(advertiserService.getAdvertiser(999L))
                .thenThrow(new AdvertiserNotFoundException("존재하지 않는 광고주입니다."));

        // when & then
        mockMvc.perform(get("/api/v1/advertisers/{advertiserId}", 999L))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("존재하지 않는 광고주입니다."));

        verify(advertiserService).getAdvertiser(999L);
    }

    @Test
    @DisplayName("광고주와 소속 광고 목록 조회 성공")
    void getAdvertiserWithAdvertisementList() throws Exception {
        // given
        Instant createdAt = Instant.parse("2026-11-28T09:00:00Z");

        AdvertisementResponseModel advertisement = new AdvertisementResponseModel(
                10L,
                1L,
                "A 광고",
                BigDecimal.valueOf(1_000_000),
                BigDecimal.valueOf(50_000),
                BigDecimal.valueOf(1_000),
                BigDecimal.valueOf(5_000),
                "ACTIVE",
                "PURCHASE",
                createdAt,
                Instant.parse("2026-12-01T00:00:00Z"),
                Instant.parse("2026-12-31T23:59:59Z"),
                "https://shop.example.com/product/10",
                new TreeSet<>(List.of("GENERAL")),
                new TreeSet<>()
        );

        AdvertiserDetailResponseModel response = new AdvertiserDetailResponseModel(
                1L,
                "A",
                "1234567890",
                "ACTIVE",
                createdAt,
                List.of(advertisement)
        );

        when(advertiserService.getAdvertiserWithAdvertisementList(1L))
                .thenReturn(response);

        // when & then
        mockMvc.perform(get("/api/v1/advertisers/{advertiserId}/advertisements", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.advertiserId").value(1))
                .andExpect(jsonPath("$.advertiserName").value("A"))
                .andExpect(jsonPath("$.advertisements.length()").value(1))
                .andExpect(jsonPath("$.advertisements[0].advertisementId").value(10))
                .andExpect(jsonPath("$.advertisements[0].advertisementName").value("A 광고"))
                .andExpect(jsonPath("$.advertisements[0].status").value("ACTIVE"))
                .andExpect(jsonPath("$.advertisements[0].landingUrl")
                        .value("https://shop.example.com/product/10"));

        verify(advertiserService).getAdvertiserWithAdvertisementList(1L);
    }

    @Test
    @DisplayName("광고주 차단과 해제 성공 시 204, 없는 광고주면 404 반환")
    void blockAndUnblock() throws Exception {
        doThrow(new AdvertiserNotFoundException("존재하지 않는 광고주입니다."))
                .when(advertiserService).blockAdvertiser(999L);

        mockMvc.perform(post("/api/v1/admin/advertisers/{advertiserId}/block", 1L))
                .andExpect(status().isNoContent());
        mockMvc.perform(post("/api/v1/admin/advertisers/{advertiserId}/unblock", 2L))
                .andExpect(status().isNoContent());
        mockMvc.perform(post("/api/v1/admin/advertisers/{advertiserId}/block", 999L))
                .andExpect(status().isNotFound());

        verify(advertiserService).blockAdvertiser(1L);
        verify(advertiserService).unblockAdvertiser(2L);
    }

    @Test
    @DisplayName("등록된 광고가 없는 광고주는 빈 광고 목록 반환")
    void getAdvertiserWithEmptyAdvertisementList() throws Exception {
        // given
        Instant createdAt = Instant.parse("2026-11-28T09:00:00Z");

        AdvertiserDetailResponseModel response = new AdvertiserDetailResponseModel(
                1L,
                "신규 광고주",
                "1234567890",
                "ACTIVE",
                createdAt,
                List.of()
        );

        when(advertiserService.getAdvertiserWithAdvertisementList(1L))
                .thenReturn(response);

        // when & then
        mockMvc.perform(get("/api/v1/advertisers/{advertiserId}/advertisements", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.advertiserId").value(1))
                .andExpect(jsonPath("$.advertiserName").value("신규 광고주"))
                .andExpect(jsonPath("$.advertisements").isEmpty());

        verify(advertiserService).getAdvertiserWithAdvertisementList(1L);
    }
}