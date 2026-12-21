package io.github.hyuk.adsettlement.publisher.implement;

import io.github.hyuk.adsettlement.publisher.business.model.AdPlacementInfo;
import io.github.hyuk.adsettlement.publisher.exception.AdPlacementNotFoundException;
import io.github.hyuk.adsettlement.publisher.exception.DuplicatePublisherIdAndPlacementNameException;
import io.github.hyuk.adsettlement.publisher.persistence.AdPlacement;
import io.github.hyuk.adsettlement.publisher.persistence.AdPlacementRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class AdPlacementReader {
    private final AdPlacementRepository adPlacementRepository;

    public void validateNotExists(Long publisherId, String placementName) {
        if (adPlacementRepository.existsByPublisherIdAndPlacementName(publisherId, placementName)) {
            throw new DuplicatePublisherIdAndPlacementNameException("이미 등록된 배너 위치입니다");
        }
    }

    public AdPlacementInfo getAdPlacement(Long adPlacementId) {
        AdPlacement adPlacement = adPlacementRepository.findById(adPlacementId)
                .orElseThrow(() -> new AdPlacementNotFoundException("존재하지 않는 배너 번호입니다"));

        return AdPlacementMapper.toInfo(adPlacement);
    }

    // 없는 지면은 결과에서 빠진다. DB는 순서를 보장하지 않으므로 요청한 순서대로 다시 맞춘다
    public List<AdPlacementInfo> getAdPlacements(List<Long> placementIds) {
        Map<Long, AdPlacementInfo> adPlacementsById = adPlacementRepository.findAllById(placementIds).stream()
                .map(AdPlacementMapper::toInfo)
                .collect(Collectors.toMap(AdPlacementInfo::placementId, Function.identity()));

        return placementIds.stream()
                .map(adPlacementsById::get)
                .filter(Objects::nonNull)
                .toList();
    }

    public List<AdPlacementInfo> getAdPlacementList(Long publisherId) {
        List<AdPlacement> adPlacementList = adPlacementRepository.findAllByPublisherId(publisherId);

        return adPlacementList.stream()
                .map(AdPlacementMapper::toInfo)
                .toList();
    }
}
