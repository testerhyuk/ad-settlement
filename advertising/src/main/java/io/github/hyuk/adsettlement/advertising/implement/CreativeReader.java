package io.github.hyuk.adsettlement.advertising.implement;

import io.github.hyuk.adsettlement.advertising.business.model.CreativeInfo;
import io.github.hyuk.adsettlement.advertising.persistence.Creative;
import io.github.hyuk.adsettlement.advertising.persistence.CreativeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class CreativeReader {
    private final CreativeRepository creativeRepository;

    public List<CreativeInfo> getCreativeList(Long advertisementId) {
        return creativeRepository.findAllByAdvertisementId(advertisementId)
                .stream()
                .map(CreativeMapper::toInfo)
                .toList();
    }

    public List<CreativeInfo> getSatisfiedCandidates(
            List<Long> advertisementIds,
            List<String> formats,
            List<String> sizes
    ) {
        List<Creative> finalCandidates = creativeRepository.findCandidatesByAdvertisementId(
                advertisementIds,
                formats,
                sizes
        );

        return finalCandidates.stream()
                .map(candidate -> {
                    return new CreativeInfo(
                            candidate.getCreativeId(),
                            candidate.getAdvertisementId(),
                            candidate.getFormat().name(),
                            candidate.getSize().name(),
                            candidate.getImageUrl(),
                            candidate.getCreatedAt()
                    );
                })
                .toList();
    }
}
