package io.github.hyuk.adsettlement.adevent.presentation;

import io.github.hyuk.adsettlement.adevent.business.AdConversionService;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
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
                request.occurredAt()
        ))
                .thenReturn(conversionId);

        // when & then
        mockMvc.perform(post("/api/v1/ad-events/conversions")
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
                request.occurredAt()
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
}