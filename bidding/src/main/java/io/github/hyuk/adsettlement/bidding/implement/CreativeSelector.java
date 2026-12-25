package io.github.hyuk.adsettlement.bidding.implement;

import io.github.hyuk.adsettlement.bidding.business.model.AdvertisementCandidate;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.random.RandomGenerator;

/**
 * 소재 선택: 뽑힌 광고의 소재 중 지면에 나갈 하나를 고른다
 */
@Component
@RequiredArgsConstructor
public class CreativeSelector {
    private final RandomGenerator randomGenerator;

    /**
     * 지면의 형식과 크기가 모두 맞는 소재 중 하나를 같은 확률로 고른다
     * - creatives: 뽑힌 광고의 소재 목록. 다른 지면에 맞는 소재도 섞여 있다
     * - 맞는 소재가 하나 이상 있어야 한다. 맞는 소재가 없는 광고는 순위를 정하기 전에 빠져 있어야 한다
     */
    public AdvertisementCandidate.CreativeInfo select(
            List<AdvertisementCandidate.CreativeInfo> creatives,
            String format,
            String size
    ) {
        List<AdvertisementCandidate.CreativeInfo> matched = creatives.stream()
                .filter(creative -> creative.format().equals(format) && creative.size().equals(size))
                .toList();

        return matched.get(randomGenerator.nextInt(matched.size()));
    }
}
