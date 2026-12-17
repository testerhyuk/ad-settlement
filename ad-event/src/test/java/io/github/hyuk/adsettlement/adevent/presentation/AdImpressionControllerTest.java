
package io.github.hyuk.adsettlement.adevent.presentation;

import io.github.hyuk.adsettlement.adevent.business.AdImpressionService;
import io.github.hyuk.adsettlement.adevent.exception.AdSelectionExpiredException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AdImpressionController.class)
class AdImpressionControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AdImpressionService adImpressionService;

    @Test
    void 정상적인_요청이면_노출_ID를_반환한다() throws Exception {
        // given
        UUID adSelectionId = UUID.randomUUID();
        UUID impressionId = UUID.randomUUID();

        when(adImpressionService.saveImpression(adSelectionId))
                .thenReturn(impressionId);

        // when & then
        mockMvc.perform(post("/api/v1/ad-events/impressions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "adSelectionId": "%s"
                                }
                                """.formatted(adSelectionId)))
                .andExpect(status().isCreated())
                .andExpect(content().string("\"" + impressionId + "\""));

        verify(adImpressionService).saveImpression(adSelectionId);
    }

    @Test
    void 잘못된_UUID가_전달되면_400을_반환한다() throws Exception {
        // given
        String invalidRequest = """
                {
                    "adSelectionId": "invalid-uuid"
                }
                """;

        // when & then
        mockMvc.perform(post("/api/v1/ad-events/impressions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidRequest))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(adImpressionService);
    }

    @Test
    void 유효_시간이_지난_광고면_422를_반환한다() throws Exception {
        // given
        UUID adSelectionId = UUID.randomUUID();

        when(adImpressionService.saveImpression(adSelectionId))
                .thenThrow(new AdSelectionExpiredException("유효 시간이 지난 광고입니다."));

        // when & then
        mockMvc.perform(post("/api/v1/ad-events/impressions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "adSelectionId": "%s"
                                }
                                """.formatted(adSelectionId)))
                .andExpect(status().isUnprocessableContent());
    }

    @Test
    void 다른_출처의_브라우저_요청을_허용한다() throws Exception {
        // 브라우저가 POST 전에 보내는 OPTIONS 요청
        mockMvc.perform(options("/api/v1/ad-events/impressions")
                        .header("Origin", "https://publisher.example")
                        .header("Access-Control-Request-Method", "POST")
                        .header("Access-Control-Request-Headers", "Content-Type"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "*"));
    }
}
