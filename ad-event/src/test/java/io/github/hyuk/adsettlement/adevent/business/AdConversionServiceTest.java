
package io.github.hyuk.adsettlement.adevent.business;

import io.github.hyuk.adsettlement.adevent.business.model.AdSelectionAdvertisementInfo;
import io.github.hyuk.adsettlement.adevent.business.model.AdSelectionAdvertisementType;
import io.github.hyuk.adsettlement.adevent.business.port.AdSelectionQueryPort;
import io.github.hyuk.adsettlement.adevent.business.port.AdvertisementQueryPort;
import io.github.hyuk.adsettlement.adevent.exception.ClickIdNotFoundException;
import io.github.hyuk.adsettlement.adevent.exception.ConversionPeriodExpiredException;
import io.github.hyuk.adsettlement.adevent.exception.ExternalConversionIdConflictException;
import io.github.hyuk.adsettlement.adevent.exception.InvalidConversionTimeException;
import io.github.hyuk.adsettlement.adevent.exception.PurchaseConversionLimitExceededException;
import io.github.hyuk.adsettlement.adevent.implement.AdClickReader;
import io.github.hyuk.adsettlement.adevent.implement.AdConversionAppender;
import io.github.hyuk.adsettlement.adevent.implement.AdConversionReader;
import io.github.hyuk.adsettlement.adevent.implement.AdImpressionReader;
import io.github.hyuk.adsettlement.adevent.persistence.AdClick;
import io.github.hyuk.adsettlement.adevent.persistence.AdConversion;
import io.github.hyuk.adsettlement.adevent.presentation.dto.AdConversionRequest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Duration;
import java.util.Optional;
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

    @InjectMocks
    private AdConversionService adConversionService;

    private Fixture given(
            AdSelectionAdvertisementType advertisementType,
            Duration occurredAfterClick,
            String externalConversionId
    ) {
        AdClick adClick = AdClick.create(
                UUID.randomUUID(),
                UUID.randomUUID()
        );

        UUID clickId = adClick.getClickId();
        UUID adSelectionId = UUID.randomUUID();

        Long advertisementId = 1L;
        Long advertiserId = 1L;

        AdConversionRequest request = new AdConversionRequest(
                clickId,
                externalConversionId,
                adClick.getReceivedAt().plus(occurredAfterClick)
        );

        when(adClickReader.findByClickIdForUpdate(clickId))
                .thenReturn(adClick);

        when(adImpressionReader.getAdSelectionIdByImpressionId(
                adClick.getImpressionId()
        )).thenReturn(adSelectionId);

        when(adSelectionQueryPort
                .getAdvertisementIdAndAdvertisementTypeByAdSelectionId(adSelectionId))
                .thenReturn(new AdSelectionAdvertisementInfo(
                        advertisementId,
                        advertisementType
                ));

        when(advertisementQueryPort
                .getAdvertiserIdByAdvertisementId(advertisementId))
                .thenReturn(advertiserId);

        return new Fixture(adClick, advertiserId, request);
    }

    @Test
    void 정상적으로_전환_요청시_신규_conversionId_반환() {
        Fixture fixture = given(
                AdSelectionAdvertisementType.PURCHASE,
                Duration.ofMinutes(1),
                "ORDER-001"
        );

        when(adConversionReader
                .findOptionalByAdvertiserIdAndExternalConversionId(1L, "ORDER-001"))
                .thenReturn(Optional.empty());

        when(adConversionReader.countByClickId(fixture.adClick().getClickId()))
                .thenReturn(0L);

        when(adConversionAppender.appendIfAbsent(any(AdConversion.class)))
                .thenReturn(true);

        UUID conversionId =
                adConversionService.saveConversion(fixture.request());

        assertNotNull(conversionId);

        verify(adClickReader)
                .findByClickIdForUpdate(fixture.adClick().getClickId());

        verify(adConversionAppender)
                .appendIfAbsent(any(AdConversion.class));
    }

    @Test
    void 존재하지_않는_clickId가_전달되면_ClickIdNotFoundException_발생() {
        AdConversionRequest request = new AdConversionRequest(
                UUID.randomUUID(),
                "ORDER-001",
                java.time.Instant.now()
        );

        when(adClickReader.findByClickIdForUpdate(request.clickId()))
                .thenThrow(new ClickIdNotFoundException(
                        "해당 광고를 클릭한 정보가 없습니다."
                ));

        assertThrows(
                ClickIdNotFoundException.class,
                () -> adConversionService.saveConversion(request)
        );

        verifyNoInteractions(
                adImpressionReader,
                adSelectionQueryPort,
                advertisementQueryPort,
                adConversionAppender,
                adConversionReader
        );
    }

    @Test
    void 클릭_이후가_아닌_시점에_전환_발생시_InvalidConversionTimeException_발생() {
        Fixture fixture = given(
                AdSelectionAdvertisementType.PURCHASE,
                Duration.ZERO,
                "ORDER-001"
        );

        assertThrows(
                InvalidConversionTimeException.class,
                () -> adConversionService.saveConversion(fixture.request())
        );

        verifyNoInteractions(adConversionAppender, adConversionReader);
    }

    @Test
    void 클릭_후_7일_초과되면_ConversionPeriodExpiredException_발생() {
        Fixture fixture = given(
                AdSelectionAdvertisementType.PURCHASE,
                Duration.ofDays(8),
                "ORDER-001"
        );

        assertThrows(
                ConversionPeriodExpiredException.class,
                () -> adConversionService.saveConversion(fixture.request())
        );

        verifyNoInteractions(adConversionAppender, adConversionReader);
    }

    @Test
    void 클릭_이후_정확히_7일째에는_전환되어야_한다() {
        Fixture fixture = given(
                AdSelectionAdvertisementType.PURCHASE,
                Duration.ofDays(7),
                "ORDER-001"
        );

        when(adConversionReader
                .findOptionalByAdvertiserIdAndExternalConversionId(1L, "ORDER-001"))
                .thenReturn(Optional.empty());

        when(adConversionReader.countByClickId(fixture.adClick().getClickId()))
                .thenReturn(0L);

        when(adConversionAppender.appendIfAbsent(any(AdConversion.class)))
                .thenReturn(true);

        assertNotNull(adConversionService.saveConversion(fixture.request()));

        verify(adConversionAppender).appendIfAbsent(any(AdConversion.class));
    }

    @Test
    void 기존_전환이면_기존_conversionId를_반환한다() {
        Fixture fixture = given(
                AdSelectionAdvertisementType.PURCHASE,
                Duration.ofMinutes(5),
                "ORDER-001"
        );

        AdConversion existing = AdConversion.create(
                fixture.adClick().getClickId(),
                fixture.advertiserId(),
                "ORDER-001",
                fixture.request().occurredAt()
        );

        when(adConversionReader
                .findOptionalByAdvertiserIdAndExternalConversionId(1L, "ORDER-001"))
                .thenReturn(Optional.of(existing));

        UUID conversionId =
                adConversionService.saveConversion(fixture.request());

        assertEquals(existing.getConversionId(), conversionId);

        verify(adConversionReader, never())
                .countByClickId(any(UUID.class));

        verify(adConversionAppender, never())
                .appendIfAbsent(any(AdConversion.class));
    }

    @Test
    void 동일한_전환_ID에_다른_클릭_ID라면_예외가_발생한다() {
        Fixture fixture = given(
                AdSelectionAdvertisementType.PURCHASE,
                Duration.ofMinutes(5),
                "ORDER-001"
        );

        AdConversion existing = AdConversion.create(
                UUID.randomUUID(),
                fixture.advertiserId(),
                "ORDER-001",
                fixture.request().occurredAt()
        );

        when(adConversionReader
                .findOptionalByAdvertiserIdAndExternalConversionId(1L, "ORDER-001"))
                .thenReturn(Optional.of(existing));

        assertThrows(
                ExternalConversionIdConflictException.class,
                () -> adConversionService.saveConversion(fixture.request())
        );

        verify(adConversionAppender, never())
                .appendIfAbsent(any(AdConversion.class));
    }

    @Test
    void PURCHASE_4건이_저장된_상태에서_5번째_전환은_허용한다() {
        Fixture fixture = given(
                AdSelectionAdvertisementType.PURCHASE,
                Duration.ofMinutes(1),
                "ORDER-005"
        );

        when(adConversionReader
                .findOptionalByAdvertiserIdAndExternalConversionId(1L, "ORDER-005"))
                .thenReturn(Optional.empty());

        when(adConversionReader.countByClickId(fixture.adClick().getClickId()))
                .thenReturn(4L);

        when(adConversionAppender.appendIfAbsent(any(AdConversion.class)))
                .thenReturn(true);

        assertNotNull(adConversionService.saveConversion(fixture.request()));

        verify(adConversionAppender).appendIfAbsent(any(AdConversion.class));
    }

    @Test
    void PURCHASE_5건이_저장된_상태에서_6번째_전환은_거부한다() {
        Fixture fixture = given(
                AdSelectionAdvertisementType.PURCHASE,
                Duration.ofMinutes(1),
                "ORDER-006"
        );

        when(adConversionReader
                .findOptionalByAdvertiserIdAndExternalConversionId(1L, "ORDER-006"))
                .thenReturn(Optional.empty());

        when(adConversionReader.countByClickId(fixture.adClick().getClickId()))
                .thenReturn(5L);

        assertThrows(
                PurchaseConversionLimitExceededException.class,
                () -> adConversionService.saveConversion(fixture.request())
        );

        verify(adConversionAppender, never())
                .appendIfAbsent(any(AdConversion.class));
    }

    @Test
    void SIGN_UP은_PURCHASE_5회_제한을_적용하지_않는다() {
        Fixture fixture = given(
                AdSelectionAdvertisementType.SIGN_UP,
                Duration.ofMinutes(1),
                "SIGNUP-001"
        );

        when(adConversionReader
                .findOptionalByAdvertiserIdAndExternalConversionId(1L, "SIGNUP-001"))
                .thenReturn(Optional.empty());

        when(adConversionAppender.appendIfAbsent(any(AdConversion.class)))
                .thenReturn(true);

        assertNotNull(adConversionService.saveConversion(fixture.request()));

        verify(adConversionReader, never())
                .countByClickId(any(UUID.class));

        verify(adConversionAppender).appendIfAbsent(any(AdConversion.class));
    }

    @Test
    void 서로_다른_clickId는_각각_독립적으로_전환_횟수를_계산한다() {
        Fixture firstClick = given(
                AdSelectionAdvertisementType.PURCHASE,
                Duration.ofMinutes(1),
                "ORDER-FIRST"
        );

        Fixture secondClick = given(
                AdSelectionAdvertisementType.PURCHASE,
                Duration.ofMinutes(1),
                "ORDER-SECOND"
        );

        when(adConversionReader
                .findOptionalByAdvertiserIdAndExternalConversionId(1L, "ORDER-FIRST"))
                .thenReturn(Optional.empty());

        when(adConversionReader
                .findOptionalByAdvertiserIdAndExternalConversionId(1L, "ORDER-SECOND"))
                .thenReturn(Optional.empty());

        when(adConversionReader.countByClickId(firstClick.adClick().getClickId()))
                .thenReturn(5L);

        when(adConversionReader.countByClickId(secondClick.adClick().getClickId()))
                .thenReturn(0L);

        when(adConversionAppender.appendIfAbsent(any(AdConversion.class)))
                .thenReturn(true);

        assertThrows(
                PurchaseConversionLimitExceededException.class,
                () -> adConversionService.saveConversion(firstClick.request())
        );

        assertNotNull(
                adConversionService.saveConversion(secondClick.request())
        );

        verify(adConversionReader)
                .countByClickId(firstClick.adClick().getClickId());

        verify(adConversionReader)
                .countByClickId(secondClick.adClick().getClickId());
    }

    private record Fixture(
            AdClick adClick,
            Long advertiserId,
            AdConversionRequest request
    ) {
    }
}
