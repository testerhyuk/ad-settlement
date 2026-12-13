package io.github.hyuk.adsettlement.publisher.implement;

import io.github.hyuk.adsettlement.publisher.business.model.AdPlacementInfo;
import io.github.hyuk.adsettlement.publisher.business.model.PublisherInfo;
import io.github.hyuk.adsettlement.publisher.exception.DuplicatePublisherIdAndPlacementNameException;
import io.github.hyuk.adsettlement.publisher.exception.InvalidAdPlacementImageSizeException;
import io.github.hyuk.adsettlement.publisher.persistence.AdPlacement;
import io.github.hyuk.adsettlement.publisher.persistence.AdPlacementRepository;
import io.github.hyuk.adsettlement.publisher.persistence.enums.AdPlacementImageSize;
import lombok.RequiredArgsConstructor;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AdPlacementAppender {
    private static final String UNIQUE_PLACEMENT_NAME_CONSTRAINT = "uk_ad_placement_publisher_name";

    private final AdPlacementRepository adPlacementRepository;

    public AdPlacementInfo append(PublisherInfo publisherInfo, String placementName, String size) {
        AdPlacementImageSize imageSize;

        try {
            imageSize = AdPlacementImageSize.valueOf(size);
        } catch (IllegalArgumentException exception) {
            throw new InvalidAdPlacementImageSizeException("잘못된 광고 배너 이미지 사이즈입니다.");
        }

        AdPlacement adPlacement = AdPlacement.create(
                publisherInfo.publisherId(),
                placementName,
                imageSize
        );

        try {
            AdPlacement savedAdPlacement = adPlacementRepository.saveAndFlush(adPlacement);

            return AdPlacementMapper.toInfo(savedAdPlacement);
        } catch (DataIntegrityViolationException exception) {
            if (isViolationOf(exception)) {
                throw new DuplicatePublisherIdAndPlacementNameException("이미 등록된 배너 위치입니다");
            }

            throw exception;
        }
    }

    private boolean isViolationOf(Throwable ex) {
        while (ex != null) {
            if (ex instanceof ConstraintViolationException exception) {
                return UNIQUE_PLACEMENT_NAME_CONSTRAINT.equals(exception.getConstraintName());
            }

            ex = ex.getCause();
        }

        return false;
    }
}
