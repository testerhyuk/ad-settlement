package io.github.hyuk.adsettlement.adapter.billing;

import io.github.hyuk.adsettlement.bidding.business.model.AdvertisementSpend;
import io.github.hyuk.adsettlement.billing.business.BillingQueryService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@DisplayName("광고별 쓴 돈 조회 어댑터 테스트")
class BiddingSpendQueryAdapterTest {
    private final BillingQueryService billingQueryService = mock(BillingQueryService.class);
    private final BiddingSpendQueryAdapter adapter = new BiddingSpendQueryAdapter(billingQueryService);

    @Test
    @DisplayName("조회된 광고는 쓴 돈을 옮기고, 과금이 없어 조회되지 않은 광고는 0원으로 채운다")
    void getSpends() {
        // given
        Instant now = Instant.parse("2026-12-23T04:30:00Z");
        BigDecimal today = new BigDecimal("500");
        BigDecimal thisMonth = new BigDecimal("9000");

        when(billingQueryService.getSpends(List.of(1L, 2L), now)).thenReturn(List.of(
                new io.github.hyuk.adsettlement.billing.business.model.AdvertisementSpend(1L, today, thisMonth)
        ));

        // when
        Map<Long, AdvertisementSpend> spends = adapter.getSpends(List.of(1L, 2L), now);

        // then
        assertEquals(
                Map.of(
                        1L, new AdvertisementSpend(today, thisMonth),
                        2L, new AdvertisementSpend(BigDecimal.ZERO, BigDecimal.ZERO)
                ),
                spends
        );
    }
}
