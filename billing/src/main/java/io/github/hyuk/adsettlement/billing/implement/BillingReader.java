package io.github.hyuk.adsettlement.billing.implement;

import io.github.hyuk.adsettlement.billing.business.model.AdvertisementSpend;
import io.github.hyuk.adsettlement.billing.persistence.BillingRepository;
import io.github.hyuk.adsettlement.billing.persistence.enums.BillingType;
import io.github.hyuk.adsettlement.billing.persistence.projection.AdvertisementSpendSum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class BillingReader {
    private static final ZoneId ZONE = ZoneId.of("Asia/Seoul");

    private final BillingRepository billingRepository;

    public Long countCpa(UUID impressionId) {
        return billingRepository.countByImpressionIdAndBillingType(
                impressionId,
                BillingType.CPA
        );
    }

    public List<AdvertisementSpend> sumSpends(
            List<Long> advertisementIds,
            Instant now
    ) {
        LocalDate today = now.atZone(ZONE).toLocalDate();

        Instant todayStart = today.atStartOfDay(ZONE).toInstant();
        Instant monthStart = today.withDayOfMonth(1).atStartOfDay(ZONE).toInstant();

        List<AdvertisementSpendSum> billingSumSpends = billingRepository.sumSpends(
                advertisementIds,
                todayStart,
                monthStart
        );

        return billingSumSpends.stream()
                .map(spend -> new AdvertisementSpend(
                        spend.getAdvertisementId(),
                        spend.getToday(),
                        spend.getThisMonth()
                ))
                .toList();
    }
}
