package io.github.hyuk.adsettlement.adevent.implement;

import io.github.hyuk.adsettlement.adevent.persistence.AdHide;
import io.github.hyuk.adsettlement.adevent.persistence.AdHideRepository;
import io.github.hyuk.adsettlement.adevent.persistence.enums.HideReason;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
@RequiredArgsConstructor
public class AdHideAppender {
    private final AdHideRepository adHideRepository;

    public boolean appendIfAbsent(
            UUID impressionId,
            UUID visitorId,
            Long advertiserId,
            Long advertisementId,
            String reason
    ) {
        AdHide adHide = AdHide.create(
                impressionId,
                visitorId,
                advertiserId,
                advertisementId,
                HideReason.valueOf(reason)
        );

        return adHideRepository.insertIfAbsent(
                adHide.getHideId(),
                adHide.getImpressionId(),
                adHide.getVisitorId(),
                adHide.getAdvertiserId(),
                adHide.getAdvertisementId(),
                adHide.getReason().name(),
                adHide.getReceivedAt()
        ) == 1;
    }
}
