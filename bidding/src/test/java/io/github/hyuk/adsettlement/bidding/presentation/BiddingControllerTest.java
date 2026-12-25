package io.github.hyuk.adsettlement.bidding.presentation;

import io.github.hyuk.adsettlement.bidding.business.BiddingService;
import io.github.hyuk.adsettlement.bidding.business.model.AdvertisementSelectionResult;
import io.github.hyuk.adsettlement.bidding.exception.PlacementCountExceededException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(BiddingController.class)
@DisplayName("비딩 컨트롤러 테스트")
class BiddingControllerTest {
    private static final String URL = "/api/v1/bidding/requests";
    private static final String ORIGIN = "https://test.com";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private BiddingService biddingService;

    @Test
    @DisplayName("여러 지면을 요청하면 지면별로 지면 ID, 선정 ID, 이미지 주소만 순서대로 반환한다")
    void requestAdvertisementsSuccess() throws Exception {
        // given: 11번 지면은 못 채웠다
        UUID first = UUID.randomUUID();
        UUID second = UUID.randomUUID();

        when(biddingService.requestAdvertisements(1L, List.of(10L, 11L, 12L), null, ORIGIN)).thenReturn(List.of(
                new AdvertisementSelectionResult(10L, first, "https://cdn.example.com/a.png"),
                new AdvertisementSelectionResult(12L, second, "https://cdn.example.com/b.png")
        ));

        // when & then
        mockMvc.perform(get(URL + "?publisherId=1&placementId=10&placementId=11&placementId=12")
                        .header("Origin", ORIGIN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].length()").value(3))
                .andExpect(jsonPath("$[0].placementId").value(10))
                .andExpect(jsonPath("$[0].adSelectionId").value(first.toString()))
                .andExpect(jsonPath("$[0].imageUrl").value("https://cdn.example.com/a.png"))
                .andExpect(jsonPath("$[1].placementId").value(12))
                .andExpect(jsonPath("$[1].adSelectionId").value(second.toString()))
                .andExpect(jsonPath("$[1].imageUrl").value("https://cdn.example.com/b.png"));
    }

    @Test
    @DisplayName("하나도 못 채우면 200과 빈 목록을 반환하고, 저장 금지와 출처 허용 헤더를 붙인다")
    void requestAdvertisementsEmpty() throws Exception {
        mockMvc.perform(get(URL + "?publisherId=1&placementId=10").header("Origin", ORIGIN))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"))
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(header().string("Access-Control-Allow-Origin", ORIGIN))
                .andExpect(header().string("Vary", "Origin"));
    }

    @Test
    @DisplayName("Origin 헤더가 없으면 null로 서비스에 넘기고 출처 허용 헤더를 붙이지 않는다")
    void requestAdvertisementsWithoutOrigin() throws Exception {
        mockMvc.perform(get(URL + "?publisherId=1&placementId=10"))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(header().doesNotExist("Access-Control-Allow-Origin"));

        verify(biddingService).requestAdvertisements(1L, List.of(10L), null, null);
    }

    @Test
    @DisplayName("visitorId가 있으면 서비스에 넘긴다")
    void requestAdvertisementsWithVisitorId() throws Exception {
        // given
        UUID visitorId = UUID.randomUUID();

        // when & then
        mockMvc.perform(get(URL + "?publisherId=1&placementId=10&visitorId=" + visitorId).header("Origin", ORIGIN))
                .andExpect(status().isOk());

        verify(biddingService).requestAdvertisements(1L, List.of(10L), visitorId, ORIGIN);
    }

    @Test
    @DisplayName("지면 수가 최대 개수를 넘으면 400과 예외 메시지를 반환한다")
    void requestAdvertisementsTooManyPlacements() throws Exception {
        // given
        when(biddingService.requestAdvertisements(any(), any(), any(), any()))
                .thenThrow(new PlacementCountExceededException("최대 10개입니다."));

        // when & then
        mockMvc.perform(get(URL + "?publisherId=1&placementId=10").header("Origin", ORIGIN))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("최대 10개입니다."));
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {
            "placementId=10",
            "publisherId=0&placementId=10",
            "publisherId=1",
            "publisherId=1&placementId=",
            "publisherId=1&placementId=10&placementId=0",
            "publisherId=1&placementId=abc",
            "publisherId=1&placementId=10&visitorId=abc"
    })
    @DisplayName("필수값이 없거나 값이 잘못되면 400을 반환하고 서비스를 부르지 않는다")
    void requestAdvertisementsInvalid(String query) throws Exception {
        mockMvc.perform(get(URL + "?" + query).header("Origin", ORIGIN))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(biddingService);
    }
}
