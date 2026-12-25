package io.github.hyuk.adsettlement.advertising.implement;

import io.github.hyuk.adsettlement.advertising.exception.AdvertiserNotFoundException;
import io.github.hyuk.adsettlement.advertising.persistence.Advertiser;
import io.github.hyuk.adsettlement.advertising.persistence.AdvertiserRepository;
import io.github.hyuk.adsettlement.advertising.persistence.enums.AdvertiserStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdvertiserUpdaterTest {
    @Mock
    private AdvertiserRepository advertiserRepository;

    @InjectMocks
    private AdvertiserUpdater advertiserUpdater;

    @Test
    @DisplayName("차단하면 BLOCKED, 해제하면 ACTIVE가 된다")
    void blockAndUnblock() {
        // given
        Advertiser advertiser = Advertiser.create("A", "1234567890");
        when(advertiserRepository.findById(1L)).thenReturn(Optional.of(advertiser));

        // when & then
        advertiserUpdater.block(1L);
        assertEquals(AdvertiserStatus.BLOCKED, advertiser.getStatus());

        advertiserUpdater.unblock(1L);
        assertEquals(AdvertiserStatus.ACTIVE, advertiser.getStatus());
    }

    @Test
    @DisplayName("없는 광고주면 예외가 난다")
    void notFound() {
        when(advertiserRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(AdvertiserNotFoundException.class, () -> advertiserUpdater.block(999L));
        assertThrows(AdvertiserNotFoundException.class, () -> advertiserUpdater.unblock(999L));
    }
}
