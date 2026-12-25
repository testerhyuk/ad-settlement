package io.github.hyuk.adsettlement.bidding.business.port;

import io.github.hyuk.adsettlement.bidding.business.model.AdvertisementCandidate;

import java.util.List;

public interface AdvertisementCandidatesQueryPort {
    List<AdvertisementCandidate> findCandidates(
            List<String> blockedCategories,
            List<String> formats,
            List<String> sizes
    );
}
