package io.github.hyuk.adsettlement.billing.presentation;

import io.github.hyuk.adsettlement.billing.business.BillingService;
import io.github.hyuk.adsettlement.billing.business.model.BillingDeductionInfo;
import io.github.hyuk.adsettlement.billing.exception.AdvertisementNotFoundException;
import io.github.hyuk.adsettlement.billing.exception.DuplicateBillingRequestException;
import io.github.hyuk.adsettlement.billing.persistence.enums.BillingType;
import io.github.hyuk.adsettlement.billing.persistence.enums.ReservationStatus;
import io.github.hyuk.adsettlement.billing.presentation.advice.BillingControllerAdvice;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(BillingController.class)
@Import(BillingControllerAdvice.class)
class BillingControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private BillingService billingService;

    @Test
    void 정상적인_요청이면_201_Created와_과금_결과를_반환한다() throws Exception {

        // given
        UUID impressionId = UUID.randomUUID();
        UUID billingId = UUID.randomUUID();
        UUID reservationId = UUID.randomUUID();

        Instant createdAt = Instant.parse("2026-12-07T10:00:00Z");
        Instant expiresAt = Instant.parse("2026-12-07T11:00:00Z");

        BillingDeductionInfo result = new BillingDeductionInfo(
                billingId,
                impressionId,
                BillingType.CPM,
                new BigDecimal("1.500"),
                reservationId,
                new BigDecimal("250"),
                ReservationStatus.RESERVED,
                createdAt,
                expiresAt
        );

        when(billingService.deduct(impressionId))
                .thenReturn(result);

        // when & then
        mockMvc.perform(post("/api/v1/billings/deductions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "impressionId": "%s"
                                }
                                """.formatted(impressionId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.billingId").value(billingId.toString()))
                .andExpect(jsonPath("$.impressionId").value(impressionId.toString()))
                .andExpect(jsonPath("$.billingType").value("CPM"))
                .andExpect(jsonPath("$.billingAmount").value(1.5))
                .andExpect(jsonPath("$.reservationId").value(reservationId.toString()))
                .andExpect(jsonPath("$.reservationAmount").value(250))
                .andExpect(jsonPath("$.status").value("RESERVED"))
                .andExpect(jsonPath("$.createdAt").value(createdAt.toString()))
                .andExpect(jsonPath("$.expiresAt").value(expiresAt.toString()));

        verify(billingService).deduct(impressionId);
    }

    @Test
    void impressionId가_누락되면_400_BadRequest를_반환한다() throws Exception {

        // given
        String request = """
                {
                    "impressionId": null
                }
                """;

        // when & then
        mockMvc.perform(post("/api/v1/billings/deductions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(billingService);
    }

    @Test
    void 중복_과금_요청이면_409_Conflict를_반환한다() throws Exception {

        // given
        UUID impressionId = UUID.randomUUID();

        when(billingService.deduct(impressionId))
                .thenThrow(new DuplicateBillingRequestException(
                        "이미 과금 처리된 광고 노출입니다."
                ));

        // when & then
        mockMvc.perform(post("/api/v1/billings/deductions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "impressionId": "%s"
                                }
                                """.formatted(impressionId)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message")
                        .value("이미 과금 처리된 광고 노출입니다."));

        verify(billingService).deduct(impressionId);
    }

    @Test
    void 광고가_존재하지_않으면_404_NotFound를_반환한다() throws Exception {

        // given
        UUID impressionId = UUID.randomUUID();

        when(billingService.deduct(impressionId))
                .thenThrow(new AdvertisementNotFoundException(
                        "해당 광고가 존재하지 않습니다."
                ));

        // when & then
        mockMvc.perform(post("/api/v1/billings/deductions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "impressionId": "%s"
                                }
                                """.formatted(impressionId)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message")
                        .value("해당 광고가 존재하지 않습니다."));

        verify(billingService).deduct(impressionId);
    }
}