package io.github.hyuk.adsettlement.publisher.implement;

import io.github.hyuk.adsettlement.publisher.business.model.AdPlacementInfo;
import io.github.hyuk.adsettlement.publisher.persistence.AdPlacement;
import io.github.hyuk.adsettlement.publisher.persistence.AdPlacementRepository;
import io.github.hyuk.adsettlement.publisher.persistence.enums.AdPlacementFormat;
import io.github.hyuk.adsettlement.publisher.persistence.enums.AdPlacementImageSize;
import io.github.hyuk.adsettlement.publisher.persistence.enums.AdPlacementStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdPlacementReaderTest {
    @Mock
    private AdPlacementRepository adPlacementRepository;

    @InjectMocks
    private AdPlacementReader adPlacementReader;

    @Test
    @DisplayName("DB가 다른 순서로 돌려줘도 요청한 순서로 맞추고, 없는 지면은 뺀다")
    void getAdPlacements() {
        // given
        List<Long> placementIds = List.of(12L, 99L, 10L, 11L);
        List<AdPlacement> found = List.of(placement(10L), placement(11L), placement(12L));

        when(adPlacementRepository.findAllById(placementIds)).thenReturn(found);

        // when
        List<AdPlacementInfo> result = adPlacementReader.getAdPlacements(placementIds);

        // then
        assertEquals(List.of(12L, 10L, 11L), result.stream().map(AdPlacementInfo::placementId).toList());
    }

    // placementId는 DB가 넣는 값이라 직접 만들 수 없어 mock을 쓴다
    private static AdPlacement placement(Long placementId) {
        AdPlacement adPlacement = mock(AdPlacement.class);

        when(adPlacement.getPlacementId()).thenReturn(placementId);
        when(adPlacement.getStatus()).thenReturn(AdPlacementStatus.ACTIVE);
        when(adPlacement.getFormat()).thenReturn(AdPlacementFormat.BANNER);
        when(adPlacement.getSize()).thenReturn(AdPlacementImageSize.MEDIUM_RECTANGLE);

        return adPlacement;
    }
}
