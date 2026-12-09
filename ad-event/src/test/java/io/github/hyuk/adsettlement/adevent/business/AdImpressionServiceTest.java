
package io.github.hyuk.adsettlement.adevent.business;

import io.github.hyuk.adsettlement.adevent.business.event.ImpressionCollectedEvent;
import io.github.hyuk.adsettlement.adevent.business.port.AdSelectionQueryPort;
import io.github.hyuk.adsettlement.adevent.exception.AdSelectionNotFoundException;
import io.github.hyuk.adsettlement.adevent.implement.AdImpressionAppender;
import io.github.hyuk.adsettlement.adevent.implement.AdImpressionReader;
import io.github.hyuk.adsettlement.adevent.persistence.AdImpression;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdImpressionServiceTest {
    @Mock
    private AdSelectionQueryPort adSelectionQueryPort;

    @Mock
    private AdImpressionReader adImpressionReader;

    @Mock
    private AdImpressionAppender adImpressionAppender;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @InjectMocks
    private AdImpressionService adImpressionService;

    @Test
    void 선정되지_않은_광고라면_예외가_발생한다() {
        // given
        UUID adSelectionId = UUID.randomUUID();

        when(adSelectionQueryPort.existsByAdSelectionId(adSelectionId))
                .thenReturn(false);

        // when & then
        assertThrows(
                AdSelectionNotFoundException.class,
                () -> adImpressionService.saveImpression(adSelectionId)
        );

        verify(adImpressionAppender, never()).appendIfAbsent(any(AdImpression.class));

        // 선정되지 않은 광고는 과금 이벤트를 발행하지 않는다
        verifyNoInteractions(eventPublisher);
    }


    @Test
    void 신규_노출이라면_새로운_impressionId를_반환한다() {
        // given
        UUID adSelectionId = UUID.randomUUID();

        when(adSelectionQueryPort.existsByAdSelectionId(adSelectionId))
                .thenReturn(true);

        when(adImpressionAppender.appendIfAbsent(any(AdImpression.class)))
                .thenReturn(true);

        org.mockito.ArgumentCaptor<AdImpression> captor =
                org.mockito.ArgumentCaptor.forClass(AdImpression.class);

        // when
        UUID result = adImpressionService.saveImpression(adSelectionId);

        // then
        verify(adImpressionAppender).appendIfAbsent(captor.capture());

        AdImpression savedImpression = captor.getValue();

        assertEquals(adSelectionId, savedImpression.getAdSelectionId());
        assertEquals(savedImpression.getImpressionId(), result);

        verifyNoInteractions(adImpressionReader);

        // 신규 노출이면 저장된 impressionId로 이벤트를 한 번 발행한다
        org.mockito.ArgumentCaptor<ImpressionCollectedEvent> eventCaptor =
                org.mockito.ArgumentCaptor.forClass(ImpressionCollectedEvent.class);

        verify(eventPublisher, times(1)).publishEvent(eventCaptor.capture());

        assertEquals(result, eventCaptor.getValue().impressionId());
    }


    @Test
    void 이미_노출된_광고라면_기존_impressionId를_반환한다() {
        // given
        UUID adSelectionId = UUID.randomUUID();
        UUID existingImpressionId = UUID.randomUUID();

        when(adSelectionQueryPort.existsByAdSelectionId(adSelectionId))
                .thenReturn(true);

        when(adImpressionAppender.appendIfAbsent(any(AdImpression.class)))
                .thenReturn(false);

        when(adImpressionReader.findExistingImpressionId(adSelectionId))
                .thenReturn(existingImpressionId);

        // when
        UUID result = adImpressionService.saveImpression(adSelectionId);

        // then
        assertEquals(existingImpressionId, result);

        verify(adImpressionAppender).appendIfAbsent(any(AdImpression.class));
        verify(adImpressionReader).findExistingImpressionId(adSelectionId);

        // 이미 노출된 광고는 이벤트를 다시 발행하지 않는다 (중복 과금 방지)
        verifyNoInteractions(eventPublisher);
    }
}
