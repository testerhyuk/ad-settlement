package io.github.hyuk.adsettlement.adevent.implement;

import io.github.hyuk.adsettlement.adevent.business.model.AdClickInfo;
import io.github.hyuk.adsettlement.adevent.exception.ClickIdNotFoundException;
import io.github.hyuk.adsettlement.adevent.persistence.AdClick;
import io.github.hyuk.adsettlement.adevent.persistence.AdClickRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
@RequiredArgsConstructor
public class AdClickReader {
    private final AdClickRepository adClickRepository;

    public AdClickInfo findByIdempotencyKey(UUID idempotencyKey) {
        AdClick adClick = adClickRepository.findByIdempotencyKey(idempotencyKey)
                .orElseThrow(() -> new IllegalStateException(
                        "중복된 클릭 요청에 해당하는 기존 클릭 정보를 조회할 수 없습니다. idempotencyKey: "
                                + idempotencyKey
                ));

        return AdClickMapper.toInfo(adClick);
    }

    public AdClickInfo findByClickId(UUID clickId) {
        AdClick adClick = adClickRepository.findById(clickId)
                .orElseThrow(() -> new ClickIdNotFoundException(
                        "해당 광고를 클릭한 정보가 없습니다. clickId:" + clickId
                ));

        return AdClickMapper.toInfo(adClick);
    }
}
