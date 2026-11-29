
package io.github.hyuk.adsettlement.publisher.business;

import io.github.hyuk.adsettlement.publisher.exception.AdPlacementNotFoundException;
import io.github.hyuk.adsettlement.publisher.exception.AdPlacementPublisherMismatchException;
import io.github.hyuk.adsettlement.publisher.exception.InactiveAdPlacementException;
import io.github.hyuk.adsettlement.publisher.exception.PublisherIdNotFoundException;
import io.github.hyuk.adsettlement.publisher.implement.AdPlacementReader;
import io.github.hyuk.adsettlement.publisher.implement.PublisherReader;
import io.github.hyuk.adsettlement.publisher.persistence.AdPlacement;
import io.github.hyuk.adsettlement.publisher.persistence.Publisher;
import io.github.hyuk.adsettlement.publisher.persistence.enums.PlacementStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PublisherPlacementQueryServiceTest {

    @Mock
    private PublisherReader publisherReader;

    @Mock
    private AdPlacementReader adPlacementReader;

    @InjectMocks
    private PublisherPlacementQueryService publisherPlacementQueryService;

    @Test
    void validateActivePlacementSuccess() {
        Publisher publisher = mock(Publisher.class);
        AdPlacement adPlacement = mock(AdPlacement.class);

        when(publisherReader.getById(1L)).thenReturn(publisher);
        when(adPlacementReader.getAdPlacement(10L)).thenReturn(adPlacement);

        when(publisher.getPublisherId()).thenReturn(1L);
        when(adPlacement.getPublisher()).thenReturn(publisher);
        when(adPlacement.getStatus()).thenReturn(PlacementStatus.ACTIVE);

        assertDoesNotThrow(() ->
                publisherPlacementQueryService.validateActivePlacement(1L, 10L)
        );
    }

    @Test
    void publisherNotFound() {
        when(publisherReader.getById(1L))
                .thenThrow(new PublisherIdNotFoundException("존재하지 않는 퍼블리셔입니다."));

        assertThrows(
                PublisherIdNotFoundException.class,
                () -> publisherPlacementQueryService.validateActivePlacement(1L, 10L)
        );
    }

    @Test
    void adPlacementNotFound() {
        Publisher publisher = mock(Publisher.class);

        when(publisherReader.getById(1L)).thenReturn(publisher);
        when(adPlacementReader.getAdPlacement(10L))
                .thenThrow(new AdPlacementNotFoundException("존재하지 않는 광고 지면입니다."));

        assertThrows(
                AdPlacementNotFoundException.class,
                () -> publisherPlacementQueryService.validateActivePlacement(1L, 10L)
        );
    }

    @Test
    void adPlacementPublisherMismatch() {
        Publisher publisher = mock(Publisher.class);
        Publisher anotherPublisher = mock(Publisher.class);
        AdPlacement adPlacement = mock(AdPlacement.class);

        when(publisherReader.getById(1L)).thenReturn(publisher);
        when(adPlacementReader.getAdPlacement(10L)).thenReturn(adPlacement);

        when(publisher.getPublisherId()).thenReturn(1L);
        when(anotherPublisher.getPublisherId()).thenReturn(2L);
        when(adPlacement.getPublisher()).thenReturn(anotherPublisher);

        assertThrows(
                AdPlacementPublisherMismatchException.class,
                () -> publisherPlacementQueryService.validateActivePlacement(1L, 10L)
        );
    }

    @Test
    void inactiveAdPlacement() {
        Publisher publisher = mock(Publisher.class);
        AdPlacement adPlacement = mock(AdPlacement.class);

        when(publisherReader.getById(1L)).thenReturn(publisher);
        when(adPlacementReader.getAdPlacement(10L)).thenReturn(adPlacement);

        when(publisher.getPublisherId()).thenReturn(1L);
        when(adPlacement.getPublisher()).thenReturn(publisher);
        when(adPlacement.getStatus()).thenReturn(PlacementStatus.INACTIVE);

        assertThrows(
                InactiveAdPlacementException.class,
                () -> publisherPlacementQueryService.validateActivePlacement(1L, 10L)
        );
    }
}