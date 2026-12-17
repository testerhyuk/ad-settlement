package io.github.hyuk.adsettlement.adevent.business;

import io.github.hyuk.adsettlement.adevent.business.event.ConversionCollectedEvent;
import io.github.hyuk.adsettlement.adevent.business.model.AdClickInfo;
import io.github.hyuk.adsettlement.adevent.business.model.AdConversionInfo;
import io.github.hyuk.adsettlement.adevent.business.port.AdSelectionQueryPort;
import io.github.hyuk.adsettlement.adevent.business.port.AdvertisementQueryPort;
import io.github.hyuk.adsettlement.adevent.exception.AdvertiserMismatchException;
import io.github.hyuk.adsettlement.adevent.exception.ClickIdNotFoundException;
import io.github.hyuk.adsettlement.adevent.exception.ConversionPeriodExpiredException;
import io.github.hyuk.adsettlement.adevent.exception.ExternalConversionIdConflictException;
import io.github.hyuk.adsettlement.adevent.exception.InvalidConversionTimeException;
import io.github.hyuk.adsettlement.adevent.implement.AdClickReader;
import io.github.hyuk.adsettlement.adevent.implement.AdConversionAppender;
import io.github.hyuk.adsettlement.adevent.implement.AdConversionReader;
import io.github.hyuk.adsettlement.adevent.implement.AdConversionValidator;
import io.github.hyuk.adsettlement.adevent.implement.AdImpressionReader;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdConversionServiceTest {
    // 7일, 8일 뒤의 전환도 미래 시각이 되지 않도록 클릭을 충분히 과거로 둔다
    private static final Instant CLICKED_AT = Instant.now().minus(Duration.ofDays(10));

    @Mock
    private AdClickReader adClickReader;

    @Mock
    private AdImpressionReader adImpressionReader;

    @Mock
    private AdSelectionQueryPort adSelectionQueryPort;

    @Mock
    private AdvertisementQueryPort advertisementQueryPort;

    @Mock
    private AdConversionAppender adConversionAppender;

    @Mock
    private AdConversionReader adConversionReader;

    // 전환 시각 경계값까지 확인하기 위해 실제 검증 로직을 사용한다
    @Spy
    private AdConversionValidator adConversionValidator = new AdConversionValidator();

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @InjectMocks
    private AdConversionService adConversionService;

    @Test
    void 정상적으로_전환_요청시_신규_conversionId_반환() {
        // given
        UUID adSelectionId = UUID.randomUUID();
        Long advertisementId = 1L;
        Long advertiserId = 1L;
        String externalConversionId = "ORDER-001";

        AdClickInfo adClick = new AdClickInfo(
                UUID.randomUUID(),
                UUID.randomUUID(),
                CLICKED_AT
        );

        UUID clickId = adClick.clickId();

        Instant clickedAt = adClick.receivedAt();
        Instant occurredAt = clickedAt.plus(Duration.ofMinutes(1));

        AdConversionInfo savedAdConversion = new AdConversionInfo(
                UUID.randomUUID(),
                clickId,
                advertiserId,
                externalConversionId,
                occurredAt,
                Instant.now()
        );

        when(adClickReader.findByClickId(clickId)).thenReturn(adClick);

        when(adImpressionReader.getAdSelectionIdByImpressionId(adClick.impressionId()))
                .thenReturn(adSelectionId);

        when(adSelectionQueryPort.getAdvertisementIdByAdSelectionId(adSelectionId))
                .thenReturn(advertisementId);

        when(advertisementQueryPort.getAdvertiserIdByAdvertisementId(advertisementId))
                .thenReturn(advertiserId);

        when(adConversionAppender.appendIfAbsent(
                clickId,
                advertiserId,
                externalConversionId,
                occurredAt
        )).thenReturn(Optional.of(savedAdConversion));

        // when
        UUID conversionId = adConversionService.saveConversion(clickId, externalConversionId, occurredAt, advertiserId);

        // then
        assertEquals(savedAdConversion.conversionId(), conversionId);

        verify(adConversionAppender).appendIfAbsent(
                clickId,
                advertiserId,
                externalConversionId,
                occurredAt
        );

        verifyNoInteractions(adConversionReader);

        // 신규 전환이면 클릭의 impressionId와 저장된 conversionId로 이벤트를 한 번 발행한다
        ArgumentCaptor<ConversionCollectedEvent> eventCaptor =
                ArgumentCaptor.forClass(ConversionCollectedEvent.class);

        verify(eventPublisher, times(1)).publishEvent(eventCaptor.capture());

        assertEquals(adClick.impressionId(), eventCaptor.getValue().impressionId());
        assertEquals(conversionId, eventCaptor.getValue().conversionId());
    }

    @Test
    void 존재하지_않는_clickId가_전달되면_ClickIdNotFoundException_발생() {
        // given
        UUID clickId = UUID.randomUUID();
        Instant occurredAt = Instant.now();

        // when
        when(adClickReader.findByClickId(clickId))
                .thenThrow(new ClickIdNotFoundException("해당 광고를 클릭한 정보가 없습니다"));

        // then
        assertThrows(
                ClickIdNotFoundException.class,
                () -> adConversionService.saveConversion(clickId, "ORDER-001", occurredAt, 1L)
        );

        verify(adClickReader).findByClickId(clickId);

        verifyNoInteractions(
                adImpressionReader,
                adSelectionQueryPort,
                advertisementQueryPort,
                adConversionAppender,
                adConversionReader,
                eventPublisher
        );
    }

    @Test
    void 클릭_이후가_아닌_시점에_전환_발생시_InvalidConversionTimeException_발생() {
        // given
        UUID adSelectionId = UUID.randomUUID();
        Long advertisementId = 1L;
        Long advertiserId = 1L;

        AdClickInfo adClick = new AdClickInfo(
                UUID.randomUUID(),
                UUID.randomUUID(),
                CLICKED_AT
        );

        UUID clickId = adClick.clickId();

        Instant clickedAt = adClick.receivedAt();
        Instant occurredAt = clickedAt.minus(Duration.ofMinutes(5));

        when(adClickReader.findByClickId(clickId)).thenReturn(adClick);

        when(adImpressionReader.getAdSelectionIdByImpressionId(adClick.impressionId()))
                .thenReturn(adSelectionId);

        when(adSelectionQueryPort.getAdvertisementIdByAdSelectionId(adSelectionId))
                .thenReturn(advertisementId);

        when(advertisementQueryPort.getAdvertiserIdByAdvertisementId(advertisementId))
                .thenReturn(advertiserId);

        // when & then
        assertThrows(
                InvalidConversionTimeException.class,
                () -> adConversionService.saveConversion(clickId, "ORDER-001", occurredAt, advertiserId)
        );

        verifyNoMoreInteractions(
                adConversionAppender,
                adConversionReader,
                eventPublisher
        );
    }

    @Test
    void 클릭_후_7일_초과되면_ConversionPeriodExpiredException_발생() {
        // given
        UUID adSelectionId = UUID.randomUUID();
        Long advertisementId = 1L;
        Long advertiserId = 1L;

        AdClickInfo adClick = new AdClickInfo(
                UUID.randomUUID(),
                UUID.randomUUID(),
                CLICKED_AT
        );

        UUID clickId = adClick.clickId();

        Instant clickedAt = adClick.receivedAt();
        Instant occurredAt = clickedAt.plus(Duration.ofDays(8));

        when(adClickReader.findByClickId(clickId)).thenReturn(adClick);

        when(adImpressionReader.getAdSelectionIdByImpressionId(adClick.impressionId()))
                .thenReturn(adSelectionId);

        when(adSelectionQueryPort.getAdvertisementIdByAdSelectionId(adSelectionId))
                .thenReturn(advertisementId);

        when(advertisementQueryPort.getAdvertiserIdByAdvertisementId(advertisementId))
                .thenReturn(advertiserId);

        // when & then
        assertThrows(
                ConversionPeriodExpiredException.class,
                () -> adConversionService.saveConversion(clickId, "ORDER-001", occurredAt, advertiserId)
        );

        verifyNoInteractions(
                adConversionAppender,
                adConversionReader,
                eventPublisher
        );
    }

    @Test
    void 클릭_이후_정확히_7일째에는_전환되어야_한다() {
        // given
        UUID adSelectionId = UUID.randomUUID();
        Long advertisementId = 1L;
        Long advertiserId = 1L;
        String externalConversionId = "ORDER-001";

        AdClickInfo adClick = new AdClickInfo(
                UUID.randomUUID(),
                UUID.randomUUID(),
                CLICKED_AT
        );

        UUID clickId = adClick.clickId();

        Instant clickedAt = adClick.receivedAt();
        Instant occurredAt = clickedAt.plus(Duration.ofDays(7));

        AdConversionInfo savedAdConversion = new AdConversionInfo(
                UUID.randomUUID(),
                clickId,
                advertiserId,
                externalConversionId,
                occurredAt,
                Instant.now()
        );

        when(adClickReader.findByClickId(clickId)).thenReturn(adClick);

        when(adImpressionReader.getAdSelectionIdByImpressionId(adClick.impressionId()))
                .thenReturn(adSelectionId);

        when(adSelectionQueryPort.getAdvertisementIdByAdSelectionId(adSelectionId))
                .thenReturn(advertisementId);

        when(advertisementQueryPort.getAdvertiserIdByAdvertisementId(advertisementId))
                .thenReturn(advertiserId);

        when(adConversionAppender.appendIfAbsent(
                clickId,
                advertiserId,
                externalConversionId,
                occurredAt
        )).thenReturn(Optional.of(savedAdConversion));

        // when
        UUID conversionId = adConversionService.saveConversion(clickId, externalConversionId, occurredAt, advertiserId);

        // then
        assertEquals(savedAdConversion.conversionId(), conversionId);

        verify(adConversionAppender).appendIfAbsent(
                clickId,
                advertiserId,
                externalConversionId,
                occurredAt
        );

        verifyNoInteractions(adConversionReader);

        // 신규 전환이면 클릭의 impressionId와 저장된 conversionId로 이벤트를 한 번 발행한다
        ArgumentCaptor<ConversionCollectedEvent> eventCaptor =
                ArgumentCaptor.forClass(ConversionCollectedEvent.class);

        verify(eventPublisher, times(1)).publishEvent(eventCaptor.capture());

        assertEquals(adClick.impressionId(), eventCaptor.getValue().impressionId());
        assertEquals(conversionId, eventCaptor.getValue().conversionId());
    }

    @Test
    void 중복_전환일_경우_기존_conversionId_반환() {
        // given
        UUID adSelectionId = UUID.randomUUID();
        Long advertisementId = 1L;
        Long advertiserId = 1L;
        String externalConversionId = "ORDER-001";

        AdClickInfo adClick = new AdClickInfo(
                UUID.randomUUID(),
                UUID.randomUUID(),
                CLICKED_AT
        );

        UUID clickId = adClick.clickId();

        Instant clickedAt = adClick.receivedAt();
        Instant occurredAt = clickedAt.plus(Duration.ofMinutes(5));

        AdConversionInfo adConversion = new AdConversionInfo(
                UUID.randomUUID(),
                clickId,
                advertiserId,
                externalConversionId,
                occurredAt,
                Instant.now()
        );

        when(adClickReader.findByClickId(clickId)).thenReturn(adClick);

        when(adImpressionReader.getAdSelectionIdByImpressionId(adClick.impressionId()))
                .thenReturn(adSelectionId);

        when(adSelectionQueryPort.getAdvertisementIdByAdSelectionId(adSelectionId))
                .thenReturn(advertisementId);

        when(advertisementQueryPort.getAdvertiserIdByAdvertisementId(advertisementId))
                .thenReturn(advertiserId);

        when(adConversionAppender.appendIfAbsent(
                clickId,
                advertiserId,
                externalConversionId,
                occurredAt
        )).thenReturn(Optional.empty());

        when(adConversionReader.findByAdvertiserIdAndExternalConversionId(
                advertiserId,
                externalConversionId
        )).thenReturn(adConversion);

        // when
        UUID conversionId = adConversionService.saveConversion(clickId, externalConversionId, occurredAt, advertiserId);

        // then

        assertEquals(adConversion.conversionId(), conversionId);

        verify(adConversionAppender).appendIfAbsent(
                clickId,
                advertiserId,
                externalConversionId,
                occurredAt
        );

        verify(adConversionReader)
                .findByAdvertiserIdAndExternalConversionId(
                        advertiserId,
                        externalConversionId
                );

        // 중복 전환은 이벤트를 다시 발행하지 않는다 (중복 과금 방지)
        verifyNoInteractions(eventPublisher);
    }

    @Test
    void 동일한_전환_ID에_다른_클릭_ID일_경우_ExternalConversionIdConflictException_발생() {
        // given
        UUID adSelectionId = UUID.randomUUID();
        Long advertisementId = 1L;
        Long advertiserId = 1L;
        String externalConversionId = "ORDER-001";

        AdClickInfo adClick = new AdClickInfo(
                UUID.randomUUID(),
                UUID.randomUUID(),
                CLICKED_AT
        );

        UUID clickId = adClick.clickId();

        Instant clickedAt = adClick.receivedAt();
        Instant occurredAt = clickedAt.plus(Duration.ofMinutes(5));

        AdConversionInfo adConversion = new AdConversionInfo(
                UUID.randomUUID(),
                UUID.randomUUID(),
                advertiserId,
                externalConversionId,
                occurredAt,
                Instant.now()
        );

        when(adClickReader.findByClickId(clickId)).thenReturn(adClick);

        when(adImpressionReader.getAdSelectionIdByImpressionId(adClick.impressionId()))
                .thenReturn(adSelectionId);

        when(adSelectionQueryPort.getAdvertisementIdByAdSelectionId(adSelectionId))
                .thenReturn(advertisementId);

        when(advertisementQueryPort.getAdvertiserIdByAdvertisementId(advertisementId))
                .thenReturn(advertiserId);

        when(adConversionAppender.appendIfAbsent(
                clickId,
                advertiserId,
                externalConversionId,
                occurredAt
        )).thenReturn(Optional.empty());

        when(adConversionReader.findByAdvertiserIdAndExternalConversionId(
                advertiserId,
                externalConversionId
        )).thenReturn(adConversion);

        // when & then
        assertThrows(
                ExternalConversionIdConflictException.class,
                () -> adConversionService.saveConversion(clickId, externalConversionId, occurredAt, advertiserId)
        );

        verifyNoInteractions(eventPublisher);
    }

    @Test
    void 광고의_광고주가_아니면_AdvertiserMismatchException_발생() {
        // given
        UUID adSelectionId = UUID.randomUUID();
        Long advertisementId = 1L;
        Long advertiserId = 1L;

        AdClickInfo adClick = new AdClickInfo(
                UUID.randomUUID(),
                UUID.randomUUID(),
                CLICKED_AT
        );

        when(adClickReader.findByClickId(adClick.clickId())).thenReturn(adClick);

        when(adImpressionReader.getAdSelectionIdByImpressionId(adClick.impressionId()))
                .thenReturn(adSelectionId);

        when(adSelectionQueryPort.getAdvertisementIdByAdSelectionId(adSelectionId))
                .thenReturn(advertisementId);

        when(advertisementQueryPort.getAdvertiserIdByAdvertisementId(advertisementId))
                .thenReturn(advertiserId);

        Long anotherAdvertiserId = 2L;
        Instant occurredAt = CLICKED_AT.plus(Duration.ofMinutes(5));

        // when & then
        assertThrows(
                AdvertiserMismatchException.class,
                () -> adConversionService.saveConversion(
                        adClick.clickId(), "ORDER-001", occurredAt, anotherAdvertiserId
                )
        );

        verifyNoInteractions(
                adConversionAppender,
                adConversionReader,
                eventPublisher
        );
    }

    @Test
    void 미래_시각의_전환이면_InvalidConversionTimeException_발생() {
        // given
        UUID adSelectionId = UUID.randomUUID();
        Long advertisementId = 1L;
        Long advertiserId = 1L;

        AdClickInfo adClick = new AdClickInfo(
                UUID.randomUUID(),
                UUID.randomUUID(),
                CLICKED_AT
        );

        when(adClickReader.findByClickId(adClick.clickId())).thenReturn(adClick);

        when(adImpressionReader.getAdSelectionIdByImpressionId(adClick.impressionId()))
                .thenReturn(adSelectionId);

        when(adSelectionQueryPort.getAdvertisementIdByAdSelectionId(adSelectionId))
                .thenReturn(advertisementId);

        when(advertisementQueryPort.getAdvertiserIdByAdvertisementId(advertisementId))
                .thenReturn(advertiserId);

        Instant occurredAt = Instant.now().plus(Duration.ofMinutes(10));

        // when & then
        assertThrows(
                InvalidConversionTimeException.class,
                () -> adConversionService.saveConversion(
                        adClick.clickId(), "ORDER-001", occurredAt, advertiserId
                )
        );

        verifyNoInteractions(
                adConversionAppender,
                adConversionReader,
                eventPublisher
        );
    }
}
