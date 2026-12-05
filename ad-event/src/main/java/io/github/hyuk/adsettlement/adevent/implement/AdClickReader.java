package io.github.hyuk.adsettlement.adevent.implement;

import io.github.hyuk.adsettlement.adevent.exception.ClickIdNotFoundException;
import io.github.hyuk.adsettlement.adevent.persistence.AdClick;
import io.github.hyuk.adsettlement.adevent.persistence.AdClickRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class AdClickReader {
    private final AdClickRepository adClickRepository;

    public AdClick findByIdempotencyKey(UUID idempotencyKey) {
        return adClickRepository.findByIdempotencyKey(idempotencyKey)
                .orElseThrow(() -> new IllegalStateException(
                        "중복된 클릭 요청에 해당하는 기존 클릭 정보를 조회할 수 없습니다. idempotencyKey: "
                                + idempotencyKey
                ));
    }

    public AdClick findByClickId(UUID clickId) {
        return adClickRepository.findById(clickId)
                .orElseThrow(() -> new ClickIdNotFoundException("해당 광고를 클릭한 정보가 없습니다"));
    }

    public AdClick findByClickIdForUpdate(UUID clickId) {
        return adClickRepository.findByClickIdForUpdate(clickId)
                .orElseThrow(() -> new ClickIdNotFoundException("해당 광고를 클릭한 정보가 없습니다"));
    }
}
