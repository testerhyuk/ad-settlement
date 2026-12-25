package io.github.hyuk.adsettlement.adevent.business;

import io.github.hyuk.adsettlement.adevent.business.port.AdSelectionQueryPort;
import io.github.hyuk.adsettlement.adevent.business.port.AdvertisementQueryPort;
import io.github.hyuk.adsettlement.adevent.exception.VisitorIdNotFoundException;
import io.github.hyuk.adsettlement.adevent.implement.AdHideAppender;
import io.github.hyuk.adsettlement.adevent.implement.AdHideValidator;
import io.github.hyuk.adsettlement.adevent.implement.AdImpressionReader;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class AdHideService {
    private final AdHideAppender adHideAppender;
    private final AdHideValidator adHideValidator;
    private final AdSelectionQueryPort adSelectionQueryPort;
    private final AdImpressionReader adImpressionReader;
    private final AdvertisementQueryPort advertisementQueryPort;

    @Transactional
    public void saveHide(UUID impressionId, String reason) {
        // 광고 숨김 이유 검증
        adHideValidator.validateReason(impressionId, reason);

        // adSelectionId 추출
        UUID adSelectionId = adImpressionReader.getAdSelectionIdByImpressionId(impressionId);

        // visitorId 추출
        UUID visitorId = adSelectionQueryPort.findVisitorId(adSelectionId)
                .orElseThrow(() -> new VisitorIdNotFoundException(
                        "방문자 ID가 없습니다. "
                        + "impressionId : " + impressionId
                        + ", adSelectionId : " + adSelectionId
                ));

        // advertisementId 추출
        Long advertisementId = adSelectionQueryPort.getAdvertisementIdByAdSelectionId(adSelectionId);

        // advertiserId 추출
        Long advertiserId = advertisementQueryPort.getAdvertiserIdByAdvertisementId(advertisementId);

        // 광고 숨김 내역 저장
        boolean inserted = adHideAppender.appendIfAbsent(
                impressionId,
                visitorId,
                advertiserId,
                advertisementId,
                reason
        );

        if (inserted) {
            log.info("광고 숨김 내역 저장 완료. visitorId={}, impressionId={}, advertiserId={}, advertisementId={}, reason={}",
                    visitorId,
                    impressionId,
                    advertiserId,
                    advertisementId,
                    reason
            );
        }
    }
}
