package io.github.hyuk.adsettlement.bidding.business;

import io.github.hyuk.adsettlement.bidding.business.model.AdSelectionInfo;
import io.github.hyuk.adsettlement.bidding.business.model.AdSelectionQueryResult;
import io.github.hyuk.adsettlement.bidding.implement.AdSelectionReader;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/**
 * 광고 선정 기록 조회 (다른 모듈 연동용)
 * - ad-event, billing이 app 어댑터를 통해 호출한다
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdSelectionQueryService {
    private final AdSelectionReader adSelectionReader;

    public boolean existsByAdSelectionId(UUID adSelectionId) {
        return adSelectionReader.existsById(adSelectionId);
    }

    public String getLandingUrl(UUID adSelectionId) {
        return adSelectionReader.getById(adSelectionId).landingUrl();
    }

    public Long getAdvertisementIdByAdSelectionId(UUID adSelectionId) {
        return adSelectionReader.getById(adSelectionId).advertisementId();
    }

    public AdSelectionQueryResult getAdSelectionInfo(UUID adSelectionId) {
        AdSelectionInfo adSelectionInfo = adSelectionReader.getById(adSelectionId);

        return new AdSelectionQueryResult(
                adSelectionInfo.adSelectionId(),
                adSelectionInfo.advertisementId(),
                adSelectionInfo.advertisementType(),
                adSelectionInfo.impressionPrice(),
                adSelectionInfo.conversionPrice(),
                adSelectionInfo.expectedConversionsPerThousandImpressions()
        );
    }

    public Optional<Instant> findExpiresAt(UUID adSelectionId) {
        return adSelectionReader.findById(adSelectionId)
                .map(AdSelectionInfo::expiresAt);
    }

    public Optional<UUID> findVisitorId(UUID adSelectionId) {
        return adSelectionReader.findById(adSelectionId)
                .map(AdSelectionInfo::visitorId);

    }
}
