package io.github.hyuk.adsettlement.advertising.implement;

import io.github.hyuk.adsettlement.advertising.business.model.CreativeInfo;
import io.github.hyuk.adsettlement.advertising.exception.InvalidCreativeSizeException;
import io.github.hyuk.adsettlement.advertising.persistence.Creative;
import io.github.hyuk.adsettlement.advertising.persistence.CreativeRepository;
import io.github.hyuk.adsettlement.advertising.persistence.enums.CreativeSize;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CreativeAppender {
    private final CreativeRepository creativeRepository;

    public CreativeInfo append(Long advertisementId, String size, String imageUrl) {
        Creative creative = Creative.create(advertisementId, toSize(size), imageUrl);

        Creative savedCreative = creativeRepository.save(creative);

        return CreativeMapper.toInfo(savedCreative);
    }

    private CreativeSize toSize(String size) {
        try {
            return CreativeSize.valueOf(size);
        } catch (IllegalArgumentException exception) {
            throw new InvalidCreativeSizeException("잘못된 소재 크기입니다.");
        }
    }
}
