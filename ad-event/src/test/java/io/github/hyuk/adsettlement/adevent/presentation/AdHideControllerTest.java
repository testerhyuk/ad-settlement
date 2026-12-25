package io.github.hyuk.adsettlement.adevent.presentation;

import io.github.hyuk.adsettlement.adevent.business.AdHideService;
import io.github.hyuk.adsettlement.adevent.exception.AdImpressionNotFoundException;
import io.github.hyuk.adsettlement.adevent.exception.HideReasonMismatchException;
import io.github.hyuk.adsettlement.adevent.exception.VisitorIdNotFoundException;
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

@WebMvcTest(AdHideController.class)
class AdHideControllerTest {

    private static final String URL = "/api/v1/ad-events/hides";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AdHideService adHideService;

    @Test
    void 정상적인_요청이면_204를_반환한다() throws Exception {
        // given
        UUID impressionId = UUID.randomUUID();

        // when & then
        mockMvc.perform(post(URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(impressionId.toString(), "NOT_INTERESTED")))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        verify(adHideService).saveHide(impressionId, "NOT_INTERESTED");
    }

    @Test
    void 없는_이유면_400을_반환한다() throws Exception {
        // given
        UUID impressionId = UUID.randomUUID();

        doThrow(new HideReasonMismatchException("잘못된 광고 숨김 이유입니다."))
                .when(adHideService).saveHide(impressionId, "UNKNOWN");

        // when & then
        mockMvc.perform(post(URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(impressionId.toString(), "UNKNOWN")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void 없는_노출이면_404를_반환한다() throws Exception {
        // given
        UUID impressionId = UUID.randomUUID();

        doThrow(new AdImpressionNotFoundException("노출된 적 없는 광고입니다."))
                .when(adHideService).saveHide(impressionId, "NOT_INTERESTED");

        // when & then
        mockMvc.perform(post(URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(impressionId.toString(), "NOT_INTERESTED")))
                .andExpect(status().isNotFound());
    }

    @Test
    void visitorId가_없는_노출이면_422를_반환한다() throws Exception {
        // given
        UUID impressionId = UUID.randomUUID();

        doThrow(new VisitorIdNotFoundException("방문자 ID가 없습니다."))
                .when(adHideService).saveHide(impressionId, "NOT_INTERESTED");

        // when & then
        mockMvc.perform(post(URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(impressionId.toString(), "NOT_INTERESTED")))
                .andExpect(status().isUnprocessableContent());
    }

    @Test
    void impressionId가_누락되면_400을_반환한다() throws Exception {
        mockMvc.perform(post(URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "reason": "NOT_INTERESTED"
                                }
                                """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(adHideService);
    }

    @Test
    void reason이_누락되면_400을_반환한다() throws Exception {
        mockMvc.perform(post(URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "impressionId": "%s"
                                }
                                """.formatted(UUID.randomUUID())))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(adHideService);
    }

    @Test
    void impressionId가_UUID_형식이_아니면_400을_반환한다() throws Exception {
        mockMvc.perform(post(URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("invalid-uuid", "NOT_INTERESTED")))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(adHideService);
    }

    @Test
    void 다른_출처의_브라우저_요청을_허용한다() throws Exception {
        // 브라우저가 POST 전에 보내는 OPTIONS 요청
        mockMvc.perform(options(URL)
                        .header("Origin", "https://publisher.example")
                        .header("Access-Control-Request-Method", "POST")
                        .header("Access-Control-Request-Headers", "Content-Type"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "*"));
    }

    private String body(String impressionId, String reason) {
        return """
                {
                    "impressionId": "%s",
                    "reason": "%s"
                }
                """.formatted(impressionId, reason);
    }
}
