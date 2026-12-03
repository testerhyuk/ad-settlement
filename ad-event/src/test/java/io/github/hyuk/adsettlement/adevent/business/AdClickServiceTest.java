
package io.github.hyuk.adsettlement.adevent.business;

import io.github.hyuk.adsettlement.adevent.business.port.AdSelectionQueryPort;
import io.github.hyuk.adsettlement.adevent.exception.AdImpressionNotFoundException;
import io.github.hyuk.adsettlement.adevent.exception.IdempotencyKeyConflictException;
import io.github.hyuk.adsettlement.adevent.implement.AdClickAppender;
import io.github.hyuk.adsettlement.adevent.implement.AdClickReader;
import io.github.hyuk.adsettlement.adevent.implement.AdImpressionReader;
import io.github.hyuk.adsettlement.adevent.persistence.AdClick;
import io.github.hyuk.adsettlement.adevent.presentation.dto.AdClickResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdClickServiceTest {

    @Mock
    private AdImpressionReader adImpressionReader;

    @Mock
    private AdSelectionQueryPort adSelectionQueryPort;

    @Mock
    private AdClickReader adClickReader;

    @Mock
    private AdClickAppender adClickAppender;

    @InjectMocks
    private AdClickService adClickService;

    @Test
    void 존재하지_않는_노출_ID라면_예외가_발생한다() {
        // given
        UUID impressionId = UUID.randomUUID();
        UUID idempotencyKey = UUID.randomUUID();

        when(adImpressionReader.getAdSelectionIdByImpressionId(impressionId))
                .thenThrow(new AdImpressionNotFoundException("노출된 적 없는 광고입니다."));

        // when & then
        assertThrows(
                AdImpressionNotFoundException.class,
                () -> adClickService.saveClick(impressionId, idempotencyKey)
        );

        verifyNoInteractions(
                adSelectionQueryPort,
                adClickReader,
                adClickAppender
        );
    }

    @Test
    void 신규_클릭이라면_새로운_clickId와_landingUrl을_반환한다() {
        // given
        UUID impressionId = UUID.randomUUID();
        UUID adSelectionId = UUID.randomUUID();
        UUID idempotencyKey = UUID.randomUUID();
        String landingUrl = "https://advertiser.com/product";

        when(adImpressionReader.getAdSelectionIdByImpressionId(impressionId))
                .thenReturn(adSelectionId);

        when(adSelectionQueryPort.getLandingUrl(adSelectionId))
                .thenReturn(landingUrl);

        when(adClickAppender.append(any(AdClick.class)))
                .thenReturn(true);

        ArgumentCaptor<AdClick> captor =
                ArgumentCaptor.forClass(AdClick.class);

        // when
        AdClickResponse result =
                adClickService.saveClick(impressionId, idempotencyKey);

        // then
        verify(adClickAppender).append(captor.capture());

        AdClick savedAdClick = captor.getValue();

        assertNotNull(result.clickId());
        assertEquals(savedAdClick.getClickId(), result.clickId());
        assertEquals(landingUrl, result.landingUrl());

        assertEquals(impressionId, savedAdClick.getImpressionId());
        assertEquals(idempotencyKey, savedAdClick.getIdempotencyKey());
        assertNotNull(savedAdClick.getReceivedAt());

        verifyNoInteractions(adClickReader);
    }

    @Test
    void 동일한_멱등성_키로_재요청하면_기존_clickId를_반환한다() {
        // given
        UUID impressionId = UUID.randomUUID();
        UUID adSelectionId = UUID.randomUUID();
        UUID idempotencyKey = UUID.randomUUID();
        String landingUrl = "https://advertiser.com/product";

        AdClick existingAdClick =
                AdClick.create(impressionId, idempotencyKey);

        when(adImpressionReader.getAdSelectionIdByImpressionId(impressionId))
                .thenReturn(adSelectionId);

        when(adSelectionQueryPort.getLandingUrl(adSelectionId))
                .thenReturn(landingUrl);

        when(adClickAppender.append(any(AdClick.class)))
                .thenReturn(false);

        when(adClickReader.findByIdempotencyKey(idempotencyKey))
                .thenReturn(existingAdClick);

        // when
        AdClickResponse result =
                adClickService.saveClick(impressionId, idempotencyKey);

        // then
        assertEquals(existingAdClick.getClickId(), result.clickId());
        assertEquals(landingUrl, result.landingUrl());

        verify(adClickAppender).append(any(AdClick.class));
        verify(adClickReader).findByIdempotencyKey(idempotencyKey);
    }

    @Test
    void 동일한_멱등성_키에_다른_노출_ID가_전달되면_예외가_발생한다() {
        // given
        UUID impressionId = UUID.randomUUID();
        UUID anotherImpressionId = UUID.randomUUID();
        UUID adSelectionId = UUID.randomUUID();
        UUID idempotencyKey = UUID.randomUUID();
        String landingUrl = "https://advertiser.com/product";

        AdClick existingAdClick =
                AdClick.create(anotherImpressionId, idempotencyKey);

        when(adImpressionReader.getAdSelectionIdByImpressionId(impressionId))
                .thenReturn(adSelectionId);

        when(adSelectionQueryPort.getLandingUrl(adSelectionId))
                .thenReturn(landingUrl);

        when(adClickAppender.append(any(AdClick.class)))
                .thenReturn(false);

        when(adClickReader.findByIdempotencyKey(idempotencyKey))
                .thenReturn(existingAdClick);

        // when & then
        assertThrows(
                IdempotencyKeyConflictException.class,
                () -> adClickService.saveClick(impressionId, idempotencyKey)
        );

        verify(adClickAppender).append(any(AdClick.class));
        verify(adClickReader).findByIdempotencyKey(idempotencyKey);
    }
}
