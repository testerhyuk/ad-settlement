package io.github.hyuk.adsettlement.advertising.implement;

import io.github.hyuk.adsettlement.advertising.business.model.CreativeInfo;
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
}
