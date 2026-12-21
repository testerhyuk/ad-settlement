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

    // 여러 지면을 한 번에 검증할 때 쓴다. 문제가 있으면 예외 대신 false를 돌려준다
    public boolean isUsable(AdPlacementInfo adPlacement, Long publisherId) {
        return adPlacement.publisherId().equals(publisherId) && adPlacement.active();
    }

    public void validateSize(String size) {
        try {
            AdPlacementImageSize.valueOf(size);
        } catch (IllegalArgumentException exception) {
            throw new InvalidAdPlacementImageSizeException("잘못된 광고 지면 사이즈입니다.");
        }
    }
}
