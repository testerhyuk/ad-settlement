package io.github.hyuk.adsettlement.adapter.billing;

import io.github.hyuk.adsettlement.bidding.business.model.AdvertisementSpend;
import io.github.hyuk.adsettlement.bidding.business.port.AdvertisementSpendQueryPort;
import io.github.hyuk.adsettlement.billing.business.BillingQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class BiddingSpendQueryAdapter implements AdvertisementSpendQueryPort {
    private final BillingQueryService billingQueryService;

    @Override
    public Map<Long, AdvertisementSpend> getSpends(List<Long> advertisementIds, Instant now) {
        Map<Long, AdvertisementSpend> spends = new HashMap<>();

        for (Long advertisementId : advertisementIds) {
            // 1. 모든 광고를 0원으로 채운다 (과금이 없는 광고는 조회 결과에 안 나오므로)
            spends.put(advertisementId, new AdvertisementSpend(
                    BigDecimal.ZERO,
                    BigDecimal.ZERO
            ));
        }

        // 2. 조회된 광고는 실제 금액으로 덮어쓴다
        billingQueryService.getSpends(advertisementIds, now).forEach(spend ->
                spends.put(
                        spend.advertisementId(),
                        new AdvertisementSpend(spend.today(), spend.thisMonth())
                )
        );

        return spends;
    }
}
