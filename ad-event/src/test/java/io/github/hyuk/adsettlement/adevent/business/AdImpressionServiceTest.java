
package io.github.hyuk.adsettlement.adevent.business;

import io.github.hyuk.adsettlement.adevent.business.event.ImpressionCollectedEvent;
import io.github.hyuk.adsettlement.adevent.business.model.AdImpressionInfo;
import io.github.hyuk.adsettlement.adevent.business.port.AdSelectionQueryPort;
import io.github.hyuk.adsettlement.adevent.exception.AdSelectionExpiredException;
import io.github.hyuk.adsettlement.adevent.exception.AdSelectionNotFoundException;
import io.github.hyuk.adsettlement.adevent.implement.AdImpressionAppender;
import io.github.hyuk.adsettlement.adevent.implement.AdImpressionReader;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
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

        when(adSelectionQueryPort.findExpiresAt(adSelectionId))
                .thenReturn(Optional.empty());

        // when & then
        assertThrows(
                AdSelectionNotFoundException.class,
                () -> adImpressionService.saveImpression(adSelectionId)
        );

        verify(adImpressionAppender, never()).appendIfAbsent(any(UUID.class));

        // 선정되지 않은 광고는 과금 이벤트를 발행하지 않는다
        verifyNoInteractions(eventPublisher);
    }


    @Test
    void 신규_노출이라면_새로운_impressionId를_반환한다() {
        // given
        UUID adSelectionId = UUID.randomUUID();

        AdImpressionInfo savedImpression =
                new AdImpressionInfo(UUID.randomUUID(), adSelectionId, Instant.now());

        when(adSelectionQueryPort.findExpiresAt(adSelectionId))
                .thenReturn(Optional.of(Instant.now().plus(Duration.ofHours(1))));

        when(adImpressionAppender.appendIfAbsent(adSelectionId))
                .thenReturn(Optional.of(savedImpression));

        // when
        UUID result = adImpressionService.saveImpression(adSelectionId);

        // then
        assertEquals(savedImpression.impressionId(), result);

        verify(adImpressionAppender).appendIfAbsent(adSelectionId);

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

        when(adSelectionQueryPort.findExpiresAt(adSelectionId))
                .thenReturn(Optional.of(Instant.now().plus(Duration.ofHours(1))));

        when(adImpressionAppender.appendIfAbsent(adSelectionId))
                .thenReturn(Optional.empty());

        when(adImpressionReader.findExistingImpressionId(adSelectionId))
                .thenReturn(existingImpressionId);

        // when
        UUID result = adImpressionService.saveImpression(adSelectionId);

        // then
        assertEquals(existingImpressionId, result);

        verify(adImpressionAppender).appendIfAbsent(adSelectionId);
        verify(adImpressionReader).findExistingImpressionId(adSelectionId);

        // 이미 노출된 광고는 이벤트를 다시 발행하지 않는다 (중복 과금 방지)
        verifyNoInteractions(eventPublisher);
    }

    @Test
    void 유효_시간이_지난_광고라면_예외가_발생한다() {
        // given
        UUID adSelectionId = UUID.randomUUID();

        when(adSelectionQueryPort.findExpiresAt(adSelectionId))
                .thenReturn(Optional.of(Instant.now().minusSeconds(1)));

        // when & then
        assertThrows(
                AdSelectionExpiredException.class,
                () -> adImpressionService.saveImpression(adSelectionId)
        );

        // 저장도, 과금 이벤트 발행도 하지 않는다
        verifyNoInteractions(adImpressionAppender, adImpressionReader, eventPublisher);
    }
}
