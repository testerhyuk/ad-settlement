package io.github.hyuk.adsettlement.advertising.presentation;

import io.github.hyuk.adsettlement.advertising.business.CreativeService;
import io.github.hyuk.adsettlement.advertising.business.model.CreativeResponseModel;
import io.github.hyuk.adsettlement.advertising.exception.AdvertisementNotFoundException;
import io.github.hyuk.adsettlement.advertising.exception.InvalidCreativeSizeException;
import io.github.hyuk.adsettlement.advertising.presentation.advice.AdvertisementExceptionHandler;
import io.github.hyuk.adsettlement.advertising.presentation.advice.CreativeExceptionHandler;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;

import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest
@Import({
        CreativeController.class,
        CreativeExceptionHandler.class,
        AdvertisementExceptionHandler.class
})
class CreativeControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CreativeService creativeService;

    @Test
    @DisplayName("소재 등록 성공 시 201 Created 반환")
    void register() throws Exception {
        when(creativeService.register(10L, 1L, "MEDIUM_RECTANGLE", "https://cdn.example.com/a.png"))
                .thenReturn(new CreativeResponseModel(
                        100L, 10L, "BANNER", "MEDIUM_RECTANGLE", "https://cdn.example.com/a.png",
                        Instant.parse("2026-12-15T09:00:00Z")
                ));

        mockMvc.perform(post("/api/v1/advertisements/{advertisementId}/creatives", 10L)
                        .requestAttr("advertiserId", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validCreativeRequestJson()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.creativeId").value(100))
                .andExpect(jsonPath("$.advertisementId").value(10))
                .andExpect(jsonPath("$.format").value("BANNER"))
                .andExpect(jsonPath("$.size").value("MEDIUM_RECTANGLE"))
                .andExpect(jsonPath("$.imageUrl").value("https://cdn.example.com/a.png"))
                .andExpect(jsonPath("$.createdAt").exists());

        verify(creativeService).register(10L, 1L, "MEDIUM_RECTANGLE", "https://cdn.example.com/a.png");
    }

    @Test
    @DisplayName("잘못된 소재 크기면 400 Bad Request 반환")
    void registerWithInvalidSize() throws Exception {
        when(creativeService.register(anyLong(), anyLong(), anyString(), anyString()))
                .thenThrow(new InvalidCreativeSizeException("잘못된 소재 크기입니다."));

        mockMvc.perform(post("/api/v1/advertisements/{advertisementId}/creatives", 10L)
                        .requestAttr("advertiserId", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validCreativeRequestJson().replace("MEDIUM_RECTANGLE", "300x250")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("잘못된 소재 크기입니다."));
    }

    @Test
    @DisplayName("존재하지 않는 광고에 소재를 등록하면 404 반환")
    void registerWithNotFoundAdvertisement() throws Exception {
        when(creativeService.register(anyLong(), anyLong(), anyString(), anyString()))
                .thenThrow(new AdvertisementNotFoundException("존재하지 않는 광고입니다. advertisementId=999"));

        mockMvc.perform(post("/api/v1/advertisements/{advertisementId}/creatives", 999L)
                        .requestAttr("advertiserId", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validCreativeRequestJson()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("존재하지 않는 광고입니다. advertisementId=999"));
    }

    @Test
    @DisplayName("크기 누락 시 400 Bad Request 반환")
    void registerWithoutSize() throws Exception {
        assertBadRequest("""
                {
                    "imageUrl": "https://cdn.example.com/a.png"
                }
                """);
    }

    @Test
    @DisplayName("이미지 URL이 비어 있으면 400 Bad Request 반환")
    void registerWithBlankImageUrl() throws Exception {
        assertBadRequest("""
                {
                    "size": "MEDIUM_RECTANGLE",
                    "imageUrl": ""
                }
                """);
    }

    private String validCreativeRequestJson() {
        return """
                {
                    "size": "MEDIUM_RECTANGLE",
                    "imageUrl": "https://cdn.example.com/a.png"
                }
                """;
    }

    private void assertBadRequest(String request) throws Exception {
        mockMvc.perform(post("/api/v1/advertisements/{advertisementId}/creatives", 10L)
                        .requestAttr("advertiserId", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isBadRequest());

        verify(creativeService, never()).register(anyLong(), anyLong(), anyString(), anyString());
    }
}
