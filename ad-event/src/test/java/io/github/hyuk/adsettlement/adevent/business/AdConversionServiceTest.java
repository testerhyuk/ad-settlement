package io.github.hyuk.adsettlement.adevent.business;

import io.github.hyuk.adsettlement.adevent.business.event.ConversionCollectedEvent;
import io.github.hyuk.adsettlement.adevent.business.port.AdSelectionQueryPort;
import io.github.hyuk.adsettlement.adevent.business.port.AdvertisementQueryPort;
import io.github.hyuk.adsettlement.adevent.exception.ClickIdNotFoundException;
import io.github.hyuk.adsettlement.adevent.exception.ConversionPeriodExpiredException;
import io.github.hyuk.adsettlement.adevent.exception.ExternalConversionIdConflictException;
import io.github.hyuk.adsettlement.adevent.exception.InvalidConversionTimeException;
import io.github.hyuk.adsettlement.adevent.implement.AdClickReader;
import io.github.hyuk.adsettlement.adevent.implement.AdConversionAppender;
import io.github.hyuk.adsettlement.adevent.implement.AdConversionReader;
import io.github.hyuk.adsettlement.adevent.implement.AdImpressionReader;
import io.github.hyuk.adsettlement.adevent.persistence.AdClick;
import io.github.hyuk.adsettlement.adevent.persistence.AdConversion;
import io.github.hyuk.adsettlement.adevent.presentation.dto.AdConversionRequest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdConversionServiceTest {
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

        AdClick adClick = AdClick.create(
                UUID.randomUUID(),
                UUID.randomUUID()
        );

        UUID clickId = adClick.getClickId();

        Instant clickedAt = adClick.getReceivedAt();
        Instant occurredAt = clickedAt.plus(Duration.ofMinutes(1));

        AdConversionRequest request = new AdConversionRequest(
                clickId,
                externalConversionId,
                occurredAt
        );

        when(adClickReader.findByClickId(request.clickId())).thenReturn(adClick);

        when(adImpressionReader.getAdSelectionIdByImpressionId(adClick.getImpressionId()))
                .thenReturn(adSelectionId);

        when(adSelectionQueryPort.getAdvertisementIdByAdSelectionId(adSelectionId))
                .thenReturn(advertisementId);

        when(advertisementQueryPort.getAdvertiserIdByAdvertisementId(advertisementId))
                .thenReturn(advertiserId);

        when(adConversionAppender.appendIfAbsent(any(AdConversion.class)))
                .thenReturn(true);

        ArgumentCaptor<AdConversion> captor = ArgumentCaptor.forClass(AdConversion.class);

        // when
        UUID conversionId = adConversionService.saveConversion(request);

        // then
        verify(adConversionAppender).appendIfAbsent(captor.capture());

        AdConversion savedAdConversion = captor.getValue();

        assertNotNull(conversionId);
        assertEquals(savedAdConversion.getConversionId(), conversionId);

        assertEquals(clickId, savedAdConversion.getClickId());
        assertEquals(advertiserId, savedAdConversion.getAdvertiserId());
        assertEquals(externalConversionId, savedAdConversion.getExternalConversionId());
        assertEquals(occurredAt, savedAdConversion.getOccurredAt());
        assertNotNull(savedAdConversion.getReceivedAt());

        verifyNoInteractions(adConversionReader);

        // 신규 전환이면 클릭의 impressionId와 저장된 conversionId로 이벤트를 한 번 발행한다
        ArgumentCaptor<ConversionCollectedEvent> eventCaptor =
                ArgumentCaptor.forClass(ConversionCollectedEvent.class);

        verify(eventPublisher, times(1)).publishEvent(eventCaptor.capture());

        assertEquals(adClick.getImpressionId(), eventCaptor.getValue().impressionId());
        assertEquals(conversionId, eventCaptor.getValue().conversionId());
    }

    @Test
    void 존재하지_않는_clickId가_전달되면_ClickIdNotFoundException_발생() {
        // given
        AdConversionRequest request = new AdConversionRequest(
                UUID.randomUUID(),
                "ORDER-001",
                Instant.now()
        );

        // when
        when(adClickReader.findByClickId(request.clickId()))
                .thenThrow(new ClickIdNotFoundException("해당 광고를 클릭한 정보가 없습니다"));

        // then
        assertThrows(
                ClickIdNotFoundException.class,
                () -> adConversionService.saveConversion(request)
        );

        verify(adClickReader).findByClickId(request.clickId());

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

        AdClick adClick = AdClick.create(
                UUID.randomUUID(),
                UUID.randomUUID()
        );

        UUID clickId = adClick.getClickId();

        Instant clickedAt = adClick.getReceivedAt();
        Instant occurredAt = clickedAt.minus(Duration.ofMinutes(5));

        AdConversionRequest request = new AdConversionRequest(
                clickId,
                "ORDER-001",
                occurredAt
        );

        when(adClickReader.findByClickId(clickId)).thenReturn(adClick);

        when(adImpressionReader.getAdSelectionIdByImpressionId(adClick.getImpressionId()))
                .thenReturn(adSelectionId);

        when(adSelectionQueryPort.getAdvertisementIdByAdSelectionId(adSelectionId))
                .thenReturn(advertisementId);

        when(advertisementQueryPort.getAdvertiserIdByAdvertisementId(advertisementId))
                .thenReturn(advertiserId);

        // when & then
        assertThrows(
                InvalidConversionTimeException.class,
                () -> adConversionService.saveConversion(request)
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

        AdClick adClick = AdClick.create(
                UUID.randomUUID(),
                UUID.randomUUID()
        );

        UUID clickId = adClick.getClickId();

        Instant clickedAt = adClick.getReceivedAt();
        Instant occurredAt = clickedAt.plus(Duration.ofDays(8));

        AdConversionRequest request = new AdConversionRequest(
                clickId,
                "ORDER-001",
                occurredAt
        );

        when(adClickReader.findByClickId(clickId)).thenReturn(adClick);

        when(adImpressionReader.getAdSelectionIdByImpressionId(adClick.getImpressionId()))
                .thenReturn(adSelectionId);

        when(adSelectionQueryPort.getAdvertisementIdByAdSelectionId(adSelectionId))
                .thenReturn(advertisementId);

        when(advertisementQueryPort.getAdvertiserIdByAdvertisementId(advertisementId))
                .thenReturn(advertiserId);

        // when & then
        assertThrows(
                ConversionPeriodExpiredException.class,
                () -> adConversionService.saveConversion(request)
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

        AdClick adClick = AdClick.create(
                UUID.randomUUID(),
                UUID.randomUUID()
        );

        UUID clickId = adClick.getClickId();

        Instant clickedAt = adClick.getReceivedAt();
        Instant occurredAt = clickedAt.plus(Duration.ofDays(7));

        AdConversionRequest request = new AdConversionRequest(
                clickId,
                externalConversionId,
                occurredAt
        );

        when(adClickReader.findByClickId(clickId)).thenReturn(adClick);

        when(adImpressionReader.getAdSelectionIdByImpressionId(adClick.getImpressionId()))
                .thenReturn(adSelectionId);

        when(adSelectionQueryPort.getAdvertisementIdByAdSelectionId(adSelectionId))
                .thenReturn(advertisementId);

        when(advertisementQueryPort.getAdvertiserIdByAdvertisementId(advertisementId))
                .thenReturn(advertiserId);

        when(adConversionAppender.appendIfAbsent(any(AdConversion.class)))
                .thenReturn(true);

        ArgumentCaptor<AdConversion> captor = ArgumentCaptor.forClass(AdConversion.class);

        // when
        UUID conversionId = adConversionService.saveConversion(request);

        verify(adConversionAppender).appendIfAbsent(captor.capture());

        AdConversion savedAdConversion = captor.getValue();

        assertNotNull(conversionId);
        assertEquals(savedAdConversion.getConversionId(), conversionId);

        assertEquals(clickId, savedAdConversion.getClickId());
        assertEquals(advertiserId, savedAdConversion.getAdvertiserId());
        assertEquals(externalConversionId, savedAdConversion.getExternalConversionId());
        assertEquals(occurredAt, savedAdConversion.getOccurredAt());
        assertNotNull(savedAdConversion.getReceivedAt());

        verifyNoInteractions(adConversionReader);

        // 신규 전환이면 클릭의 impressionId와 저장된 conversionId로 이벤트를 한 번 발행한다
        ArgumentCaptor<ConversionCollectedEvent> eventCaptor =
                ArgumentCaptor.forClass(ConversionCollectedEvent.class);

        verify(eventPublisher, times(1)).publishEvent(eventCaptor.capture());

        assertEquals(adClick.getImpressionId(), eventCaptor.getValue().impressionId());
        assertEquals(conversionId, eventCaptor.getValue().conversionId());
    }

    @Test
    void 중복_전환일_경우_기존_conversionId_반환() {
        // given
        UUID adSelectionId = UUID.randomUUID();
        Long advertisementId = 1L;
        Long advertiserId = 1L;
        String externalConversionId = "ORDER-001";

        AdClick adClick = AdClick.create(
                UUID.randomUUID(),
                UUID.randomUUID()
        );

        UUID clickId = adClick.getClickId();

        Instant clickedAt = adClick.getReceivedAt();
        Instant occurredAt = clickedAt.plus(Duration.ofMinutes(5));

        AdConversionRequest request = new AdConversionRequest(
                clickId,
                externalConversionId,
                occurredAt
        );

        AdConversion adConversion = AdConversion.create(
                clickId,
                advertiserId,
                externalConversionId,
                occurredAt
        );

        when(adClickReader.findByClickId(clickId)).thenReturn(adClick);

        when(adImpressionReader.getAdSelectionIdByImpressionId(adClick.getImpressionId()))
                .thenReturn(adSelectionId);

        when(adSelectionQueryPort.getAdvertisementIdByAdSelectionId(adSelectionId))
                .thenReturn(advertisementId);

        when(advertisementQueryPort.getAdvertiserIdByAdvertisementId(advertisementId))
                .thenReturn(advertiserId);

        when(adConversionAppender.appendIfAbsent(any(AdConversion.class)))
                .thenReturn(false);

        when(adConversionReader.findByAdvertiserIdAndExternalConversionId(
                advertiserId,
                externalConversionId
        )).thenReturn(adConversion);

        // when
        UUID conversionId = adConversionService.saveConversion(request);

        // then

        assertEquals(adConversion.getConversionId(), conversionId);

        verify(adConversionAppender).appendIfAbsent(any(AdConversion.class));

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

        AdClick adClick = AdClick.create(
                UUID.randomUUID(),
                UUID.randomUUID()
        );

        UUID clickId = adClick.getClickId();

        Instant clickedAt = adClick.getReceivedAt();
        Instant occurredAt = clickedAt.plus(Duration.ofMinutes(5));

        AdConversionRequest request = new AdConversionRequest(
                clickId,
                externalConversionId,
                occurredAt
        );

        AdConversion adConversion = AdConversion.create(
                UUID.randomUUID(),
                advertiserId,
                externalConversionId,
                occurredAt
        );

        when(adClickReader.findByClickId(clickId)).thenReturn(adClick);

        when(adImpressionReader.getAdSelectionIdByImpressionId(adClick.getImpressionId()))
                .thenReturn(adSelectionId);

        when(adSelectionQueryPort.getAdvertisementIdByAdSelectionId(adSelectionId))
                .thenReturn(advertisementId);

        when(advertisementQueryPort.getAdvertiserIdByAdvertisementId(advertisementId))
                .thenReturn(advertiserId);

        when(adConversionAppender.appendIfAbsent(any(AdConversion.class)))
                .thenReturn(false);

        when(adConversionReader.findByAdvertiserIdAndExternalConversionId(
                advertiserId,
                externalConversionId
        )).thenReturn(adConversion);

        // when & then
        assertThrows(
                ExternalConversionIdConflictException.class,
                () -> adConversionService.saveConversion(request)
        );

        verifyNoInteractions(eventPublisher);
    }
}