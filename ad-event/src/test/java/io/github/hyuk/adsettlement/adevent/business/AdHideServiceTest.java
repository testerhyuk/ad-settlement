package io.github.hyuk.adsettlement.adevent.business;

import io.github.hyuk.adsettlement.adevent.business.port.AdSelectionQueryPort;
import io.github.hyuk.adsettlement.adevent.business.port.AdvertisementQueryPort;
import io.github.hyuk.adsettlement.adevent.exception.AdImpressionNotFoundException;
import io.github.hyuk.adsettlement.adevent.exception.HideReasonMismatchException;
import io.github.hyuk.adsettlement.adevent.exception.VisitorIdNotFoundException;
import io.github.hyuk.adsettlement.adevent.implement.AdHideAppender;
import io.github.hyuk.adsettlement.adevent.implement.AdHideValidator;
import io.github.hyuk.adsettlement.adevent.implement.AdImpressionReader;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdHideServiceTest {

    // 이유 검증은 실제 동작을 쓴다
    @Spy
    private AdHideValidator adHideValidator;

    @Mock
    private AdImpressionReader adImpressionReader;

    @Mock
    private AdSelectionQueryPort adSelectionQueryPort;

    @Mock
    private AdvertisementQueryPort advertisementQueryPort;

    @Mock
    private AdHideAppender adHideAppender;

    @InjectMocks
    private AdHideService adHideService;

    @Test
    void 노출에서_찾은_방문자_광고주_광고로_숨김_기록을_저장한다() {
        // given
        UUID impressionId = UUID.randomUUID();
        UUID adSelectionId = UUID.randomUUID();
        UUID visitorId = UUID.randomUUID();
        Long advertisementId = 100L;
        Long advertiserId = 1L;

        when(adImpressionReader.getAdSelectionIdByImpressionId(impressionId))
                .thenReturn(adSelectionId);
        when(adSelectionQueryPort.findVisitorId(adSelectionId))
                .thenReturn(Optional.of(visitorId));
        when(adSelectionQueryPort.getAdvertisementIdByAdSelectionId(adSelectionId))
                .thenReturn(advertisementId);
        when(advertisementQueryPort.getAdvertiserIdByAdvertisementId(advertisementId))
                .thenReturn(advertiserId);
        when(adHideAppender.appendIfAbsent(impressionId, visitorId, advertiserId, advertisementId, "NOT_INTERESTED"))
                .thenReturn(true);

        // when
        adHideService.saveHide(impressionId, "NOT_INTERESTED");

        // then
        verify(adHideAppender).appendIfAbsent(
                impressionId, visitorId, advertiserId, advertisementId, "NOT_INTERESTED"
        );
    }

    @Test
    void 이미_숨긴_노출이면_예외_없이_끝난다() {
        // given
        UUID impressionId = UUID.randomUUID();
        UUID adSelectionId = UUID.randomUUID();
        UUID visitorId = UUID.randomUUID();

        when(adImpressionReader.getAdSelectionIdByImpressionId(impressionId))
                .thenReturn(adSelectionId);
        when(adSelectionQueryPort.findVisitorId(adSelectionId))
                .thenReturn(Optional.of(visitorId));
        when(adSelectionQueryPort.getAdvertisementIdByAdSelectionId(adSelectionId))
                .thenReturn(100L);
        when(advertisementQueryPort.getAdvertiserIdByAdvertisementId(100L))
                .thenReturn(1L);
        when(adHideAppender.appendIfAbsent(impressionId, visitorId, 1L, 100L, "TOO_FREQUENT"))
                .thenReturn(false);

        // when & then
        assertDoesNotThrow(() -> adHideService.saveHide(impressionId, "TOO_FREQUENT"));
    }

    @Test
    void 없는_이유면_예외가_발생하고_아무것도_조회하지_않는다() {
        // given
        UUID impressionId = UUID.randomUUID();

        // when & then
        assertThrows(
                HideReasonMismatchException.class,
                () -> adHideService.saveHide(impressionId, "UNKNOWN")
        );

        verifyNoInteractions(
                adImpressionReader,
                adSelectionQueryPort,
                advertisementQueryPort,
                adHideAppender
        );
    }

    @Test
    void 없는_노출이면_예외가_발생하고_저장하지_않는다() {
        // given
        UUID impressionId = UUID.randomUUID();

        when(adImpressionReader.getAdSelectionIdByImpressionId(impressionId))
                .thenThrow(new AdImpressionNotFoundException("노출된 적 없는 광고입니다."));

        // when & then
        assertThrows(
                AdImpressionNotFoundException.class,
                () -> adHideService.saveHide(impressionId, "NOT_INTERESTED")
        );

        verifyNoInteractions(adSelectionQueryPort, advertisementQueryPort, adHideAppender);
    }

    @Test
    void visitorId가_없는_노출이면_예외가_발생하고_저장하지_않는다() {
        // given
        UUID impressionId = UUID.randomUUID();
        UUID adSelectionId = UUID.randomUUID();

        when(adImpressionReader.getAdSelectionIdByImpressionId(impressionId))
                .thenReturn(adSelectionId);
        when(adSelectionQueryPort.findVisitorId(adSelectionId))
                .thenReturn(Optional.empty());

        // when & then
        assertThrows(
                VisitorIdNotFoundException.class,
                () -> adHideService.saveHide(impressionId, "INAPPROPRIATE")
        );

        verifyNoInteractions(advertisementQueryPort);
        verify(adHideAppender, never())
                .appendIfAbsent(any(), any(), anyLong(), anyLong(), anyString());
    }
}
