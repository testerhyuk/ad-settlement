package io.github.hyuk.adsettlement.bidding.implement;

import io.github.hyuk.adsettlement.bidding.business.model.AdSelectionInfo;
import io.github.hyuk.adsettlement.bidding.business.properties.BiddingFrequencyProperties;
import io.github.hyuk.adsettlement.bidding.exception.AdSelectionIdNotFoundException;
import io.github.hyuk.adsettlement.bidding.persistence.AdSelectionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class AdSelectionReader {
    private final AdSelectionRepository adSelectionRepository;
    private final BiddingFrequencyProperties biddingFrequencyProperties;

    // 없으면 AdSelectionIdNotFoundException (404)
    public AdSelectionInfo getById(UUID adSelectionId) {
        return findById(adSelectionId)
                .orElseThrow(() -> new AdSelectionIdNotFoundException(
                        "존재하지 않는 광고 선정입니다. adSelectionId=" + adSelectionId
                ));
    }

    // 없을 때의 처리를 호출한 쪽이 정한다
    public Optional<AdSelectionInfo> findById(UUID adSelectionId) {
        return adSelectionRepository.findById(adSelectionId)
                .map(AdSelectionMapper::toInfo);
    }

    public boolean existsById(UUID adSelectionId) {
        return adSelectionRepository.existsById(adSelectionId);
    }

    public List<Long> findExcludedAdvertisementIds(
            UUID visitorId,
            Instant now
    ) {
        Instant since = now.minus(biddingFrequencyProperties.window());

        return adSelectionRepository.findFrequencyExceededAdvertisementIds(
                visitorId,
                since,
                biddingFrequencyProperties.maxCount()
        );
    }
}
