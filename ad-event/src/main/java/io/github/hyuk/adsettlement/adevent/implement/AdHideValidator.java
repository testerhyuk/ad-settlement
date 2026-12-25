package io.github.hyuk.adsettlement.adevent.implement;

import io.github.hyuk.adsettlement.adevent.exception.HideReasonMismatchException;
import io.github.hyuk.adsettlement.adevent.persistence.enums.HideReason;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class AdHideValidator {
    public void validateReason(UUID impressionId, String reason) {
        try {
            HideReason.valueOf(reason);
        } catch (IllegalArgumentException e) {
            throw new HideReasonMismatchException("잘못된 광고 숨김 이유입니다. "
                    + "impressionId: " + impressionId
                    + ", reason: " + reason);
        }
    }
}
