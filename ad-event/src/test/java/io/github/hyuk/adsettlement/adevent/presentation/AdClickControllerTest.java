
package io.github.hyuk.adsettlement.adevent.presentation;

import io.github.hyuk.adsettlement.adevent.business.AdClickService;
import io.github.hyuk.adsettlement.adevent.business.model.AdClickResponseModel;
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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AdClickController.class)
class AdClickControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AdClickService adClickService;

    @Test
    void 정상적인_요청이면_클릭_ID와_랜딩_URL을_반환한다() throws Exception {
        // given
        UUID impressionId = UUID.randomUUID();
        UUID idempotencyKey = UUID.randomUUID();
        UUID clickId = UUID.randomUUID();

        String landingUrl = "https://advertiser.com/product";

        when(adClickService.saveClick(impressionId, idempotencyKey))
                .thenReturn(new AdClickResponseModel(clickId, landingUrl));

        // when & then
        mockMvc.perform(post("/api/v1/ad-events/clicks")
                        .header("Idempotency-Key", idempotencyKey.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "impressionId": "%s"
                                }
                                """.formatted(impressionId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.clickId").value(clickId.toString()))
                .andExpect(jsonPath("$.landingUrl").value(landingUrl));

        verify(adClickService).saveClick(impressionId, idempotencyKey);
    }

    @Test
    void Idempotency_Key가_없으면_400을_반환한다() throws Exception {
        // given
        UUID impressionId = UUID.randomUUID();

        // when & then
        mockMvc.perform(post("/api/v1/ad-events/clicks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "impressionId": "%s"
                                }
                                """.formatted(impressionId)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(adClickService);
    }

    @Test
    void Idempotency_Key가_UUID_형식이_아니면_400을_반환한다() throws Exception {
        // given
        UUID impressionId = UUID.randomUUID();

        // when & then
        mockMvc.perform(post("/api/v1/ad-events/clicks")
                        .header("Idempotency-Key", "invalid-uuid")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "impressionId": "%s"
                                }
                                """.formatted(impressionId)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(adClickService);
    }

    @Test
    void impressionId가_UUID_형식이_아니면_400을_반환한다() throws Exception {
        // given
        UUID idempotencyKey = UUID.randomUUID();

        // when & then
        mockMvc.perform(post("/api/v1/ad-events/clicks")
                        .header("Idempotency-Key", idempotencyKey.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "impressionId": "invalid-uuid"
                                }
                                """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(adClickService);
    }

    @Test
    void impressionId가_누락되면_400을_반환한다() throws Exception {
        // given
        UUID idempotencyKey = UUID.randomUUID();

        // when & then
        mockMvc.perform(post("/api/v1/ad-events/clicks")
                        .header("Idempotency-Key", idempotencyKey.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "impressionId": null
                                }
                                """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(adClickService);
    }

    @Test
    void 다른_출처의_브라우저_요청을_허용한다() throws Exception {
        // 브라우저가 POST 전에 보내는 OPTIONS 요청
        mockMvc.perform(options("/api/v1/ad-events/clicks")
                        .header("Origin", "https://publisher.example")
                        .header("Access-Control-Request-Method", "POST")
                        .header("Access-Control-Request-Headers", "Content-Type, Idempotency-Key"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "*"));
    }
}
