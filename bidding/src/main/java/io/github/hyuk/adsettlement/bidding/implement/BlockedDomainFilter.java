package io.github.hyuk.adsettlement.bidding.implement;

import io.github.hyuk.adsettlement.bidding.business.model.AdvertisementCandidate;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.SortedSet;

@Component
@Slf4j
public class BlockedDomainFilter {
    // 차단된 광고를 빼고 남은 후보를 리턴한다
    public List<AdvertisementCandidate> filteringBlockedDomain(
            List<AdvertisementCandidate> candidates,
            SortedSet<String> blockedDomains
    ) {
        List<AdvertisementCandidate> result = new ArrayList<>();

        for (AdvertisementCandidate candidate : candidates) {
            String host = getHost(candidate.landingUrl());

            if (host == null) {
                log.warn("landing URL에서 도메인을 읽을 수 없어 후보에서 제외. advertisementId={}, landingUrl={}",
                        candidate.advertisementId(),
                        candidate.landingUrl()
                );

                continue;
            }

            if (!isBlocked(host, blockedDomains)) {
                result.add(candidate);
            }
        }

        return result;
    }

    // url에서 호스트만 호출한다. https:///example.com/info -> example.com
    private String getHost(String landingUrl) {
        try {
            String host = URI.create(landingUrl).getHost();

            return host == null ? null : host.toLowerCase(Locale.ROOT);
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }

    // 차단 도메인과 같거나, 그 하위 도메인이면 true
    private boolean isBlocked(String host, SortedSet<String> blockedDomains) {
        for (String blockedDomain : blockedDomains) {
            if (host.equals(blockedDomain) || host.endsWith("." + blockedDomain)) {
                return true;
            }
        }

        return false;
    }
}
