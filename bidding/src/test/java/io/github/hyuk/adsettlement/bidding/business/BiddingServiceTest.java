
package io.github.hyuk.adsettlement.bidding.business;

import io.github.hyuk.adsettlement.bidding.business.port.PublisherPlacementQueryPort;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class BiddingServiceTest {

    @Mock
    private PublisherPlacementQueryPort publisherPlacementQueryPort;

    @InjectMocks
    private BiddingService biddingService;

    @Test
    void validateAdRequestSuccess() {
        biddingService.validateAdRequest(1L, 10L);

        verify(publisherPlacementQueryPort).validateActivePlacement(1L, 10L);
    }

    @Test
    void validateAdRequestFail() {
        doThrow(new IllegalStateException("광고 지면 검증 실패"))
                .when(publisherPlacementQueryPort)
                .validateActivePlacement(1L, 10L);

        assertThrows(
                IllegalStateException.class,
                () -> biddingService.validateAdRequest(1L, 10L)
        );
    }
}
