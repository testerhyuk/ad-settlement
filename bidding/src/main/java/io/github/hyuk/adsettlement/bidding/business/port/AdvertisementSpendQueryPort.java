package io.github.hyuk.adsettlement.bidding.business.port;

import io.github.hyuk.adsettlement.bidding.business.model.AdvertisementSpend;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public interface AdvertisementSpendQueryPort {
    // key: advertisementId
    Map<Long, AdvertisementSpend> getSpends(List<Long> advertisementIds, Instant now);
}
