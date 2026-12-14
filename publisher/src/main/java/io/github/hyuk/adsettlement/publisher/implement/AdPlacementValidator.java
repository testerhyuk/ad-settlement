package io.github.hyuk.adsettlement.publisher.implement;

import io.github.hyuk.adsettlement.publisher.business.model.AdPlacementInfo;
import io.github.hyuk.adsettlement.publisher.exception.AdPlacementPublisherMismatchException;
import io.github.hyuk.adsettlement.publisher.exception.InactiveAdPlacementException;
import io.github.hyuk.adsettlement.publisher.exception.InvalidAdPlacementImageSizeException;
import io.github.hyuk.adsettlement.publisher.persistence.enums.AdPlacementImageSize;
import org.springframework.stereotype.Component;

@Component
public class AdPlacementValidator {
    public void validateOwnedBy(AdPlacementInfo adPlacement, Long publisherId) {
        if (!adPlacement.publisherId().equals(publisherId)) {
            throw new AdPlacementPublisherMismatchException(
                    "해당 퍼블리셔에 속하지 않는 광고 지면입니다. publisherId=" + publisherId
                            + ", placementId=" + adPlacement.placementId()
            );
        }
    }

    public void validateActive(AdPlacementInfo adPlacement) {
        if (!adPlacement.active()) {
            throw new InactiveAdPlacementException("비활성화된 광고 지면입니다");
        }
    }

    public void validateSize(String size) {
        try {
            AdPlacementImageSize.valueOf(size);
        } catch (IllegalArgumentException exception) {
            throw new InvalidAdPlacementImageSizeException("잘못된 광고 지면 사이즈입니다.");
        }
    }
}
