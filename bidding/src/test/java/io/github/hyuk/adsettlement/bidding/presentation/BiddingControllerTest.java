
package io.github.hyuk.adsettlement.bidding.presentation;

import io.github.hyuk.adsettlement.bidding.business.BiddingService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(BiddingController.class)
class BiddingControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private BiddingService biddingService;

    @Test
    void requestAdvertisementSuccess() throws Exception {
        mockMvc.perform(post("/api/v1/bidding/requests")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                    "publisherId": 1,
                                    "placementId": 10
                                }
                                """))
                .andExpect(status().isNoContent());

        verify(biddingService).validateAdRequest(1L, 10L);
    }

    @Test
    void requestAdvertisementPublisherIdNull() throws Exception {
        mockMvc.perform(post("/api/v1/bidding/requests")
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
    void requestAdvertisementPlacementIdZero() throws Exception {
        mockMvc.perform(post("/api/v1/bidding/requests")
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
}
