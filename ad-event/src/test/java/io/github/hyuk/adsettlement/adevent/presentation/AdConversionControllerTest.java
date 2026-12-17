package io.github.hyuk.adsettlement.adevent.presentation;

import io.github.hyuk.adsettlement.adevent.business.AdConversionService;
import io.github.hyuk.adsettlement.adevent.exception.AdvertiserMismatchException;
import io.github.hyuk.adsettlement.adevent.presentation.dto.AdConversionRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AdConversionController.class)
class AdConversionControllerTest {
    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AdConversionService adConversionService;

    @Test
    void 정상적인_요청이면_전환ID를_반환() throws Exception {
        // given
        AdConversionRequest request = new AdConversionRequest(
                UUID.randomUUID(),
                "ORDER-001",
                Instant.parse("2026-12-03T10:00:00Z")
        );

        UUID conversionId = UUID.randomUUID();

        when(adConversionService.saveConversion(
                request.clickId(),
                request.externalConversionId(),
                request.occurredAt(),
                1L
        ))
                .thenReturn(conversionId);

        // when & then
        mockMvc.perform(post("/api/v1/ad-events/conversions")
                .header("X-Advertiser-Id", "1")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "clickId": "%s",
                            "externalConversionId": "%s",
                            "occurredAt": "%s"
                        }
                        """.formatted(
                                request.clickId(),
                                request.externalConversionId(),
                                request.occurredAt())))
                .andExpect(status().isCreated())
                .andExpect(content().string("\"" + conversionId + "\""));

        verify(adConversionService).saveConversion(
                request.clickId(),
                request.externalConversionId(),
                request.occurredAt(),
                1L
        );
    }

    @Test
    void 필수_값이_누락되면_400_을_반환한다() throws Exception {
        String invalidRequest = """
                {
                    "clickId": "%s",
                    "externalConversionId": "ORDER-001"
                }
            """.formatted(UUID.randomUUID());

        mockMvc.perform(post("/api/v1/ad-events/conversions")
                .contentType(MediaType.APPLICATION_JSON)
                .content(invalidRequest))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(adConversionService);
    }

    @Test
    void 광고주_헤더가_없으면_403을_반환한다() throws Exception {
        // given
        UUID clickId = UUID.randomUUID();
        Instant occurredAt = Instant.parse("2026-12-03T10:00:00Z");

        // 헤더가 없으면 null이 서비스로 넘어가고, 서비스가 거절한다
        when(adConversionService.saveConversion(clickId, "ORDER-001", occurredAt, null))
                .thenThrow(new AdvertiserMismatchException("광고주가 일치하지 않습니다."));

        // when & then
        mockMvc.perform(post("/api/v1/ad-events/conversions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "clickId": "%s",
                                    "externalConversionId": "ORDER-001",
                                    "occurredAt": "%s"
                                }
                                """.formatted(clickId, occurredAt)))
                .andExpect(status().isForbidden());
    }

    @Test
    void 전환은_CORS를_허용하지_않는다() throws Exception {
        mockMvc.perform(options("/api/v1/ad-events/conversions")
                        .header("Origin", "https://publisher.example")
                        .header("Access-Control-Request-Method", "POST"))
                .andExpect(header().doesNotExist("Access-Control-Allow-Origin"));
    }
}
