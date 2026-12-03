package io.github.hyuk.adsettlement.advertising.business;

import io.github.hyuk.adsettlement.advertising.business.model.AdvertisementCandidate;
import io.github.hyuk.adsettlement.advertising.exception.AdvertiserNotFoundException;
import io.github.hyuk.adsettlement.advertising.persistence.AdvertisementRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdvertisementQueryService {
    private final AdvertisementRepository advertisementRepository;

    public List<AdvertisementCandidate> findCandidates() {
        return advertisementRepository
                .findCandidates(Instant.now())
                .stream()
                .map(AdvertisementCandidate::from)
                .toList();
    }

    public Long getAdvertiserIdByAdvertisementId(Long advertisementId) {
        return advertisementRepository.findById(advertisementId)
                .orElseThrow(() -> new AdvertiserNotFoundException("해당 광고주가 존재하지 않습니다."))
                .getAdvertiser().getAdvertiserId();
    }
}
