package io.github.hyuk.adsettlement.adevent.implement;

import io.github.hyuk.adsettlement.adevent.business.model.AdConversionInfo;
import io.github.hyuk.adsettlement.adevent.persistence.AdConversion;
import io.github.hyuk.adsettlement.adevent.persistence.AdConversionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AdConversionReader {
    private final AdConversionRepository adConversionRepository;

    public AdConversionInfo findByAdvertiserIdAndExternalConversionId(
            Long advertiserId,
            String externalConversionId
    ) {
        AdConversion adConversion = adConversionRepository
                .findByAdvertiserIdAndExternalConversionId(
                        advertiserId,
                        externalConversionId
                )
                .orElseThrow(() -> new IllegalStateException(
                        "중복 전환으로 판단했으나 기존 전환 정보를 조회할 수 없습니다. "
                        + "advertiserId: " + advertiserId
                        + ", externalConversionId: " + externalConversionId
                ));

        return AdConversionMapper.toInfo(adConversion);
    }
}
