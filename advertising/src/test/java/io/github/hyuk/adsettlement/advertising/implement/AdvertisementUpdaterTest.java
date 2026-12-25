package io.github.hyuk.adsettlement.advertising.implement;

import io.github.hyuk.adsettlement.advertising.exception.AdvertisementNotBannedException;
import io.github.hyuk.adsettlement.advertising.exception.AdvertisementNotFoundException;
import io.github.hyuk.adsettlement.advertising.exception.AdvertisementNotPausedException;
import io.github.hyuk.adsettlement.advertising.persistence.AdvertisementRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdvertisementUpdaterTest {
    @Mock
    private AdvertisementRepository advertisementRepository;

    @InjectMocks
    private AdvertisementUpdater advertisementUpdater;

    @Test
    @DisplayName("상태가 바뀌면 예외 없이 끝난다")
    void success() {
        when(advertisementRepository.ban(10L)).thenReturn(1);
        when(advertisementRepository.unban(10L)).thenReturn(1);
        when(advertisementRepository.resume(10L)).thenReturn(1);

        assertDoesNotThrow(() -> advertisementUpdater.ban(10L));
        assertDoesNotThrow(() -> advertisementUpdater.unban(10L));
        assertDoesNotThrow(() -> advertisementUpdater.resume(10L));
    }

    @Test
    @DisplayName("없는 광고면 중지, 해제, 재개 모두 AdvertisementNotFoundException이 난다")
    void notFound() {
        when(advertisementRepository.existsById(999L)).thenReturn(false);

        assertThrows(AdvertisementNotFoundException.class, () -> advertisementUpdater.ban(999L));
        assertThrows(AdvertisementNotFoundException.class, () -> advertisementUpdater.unban(999L));
        assertThrows(AdvertisementNotFoundException.class, () -> advertisementUpdater.resume(999L));
    }

    @Test
    @DisplayName("광고는 있지만 바꿀 수 있는 상태가 아니면 상태 예외가 난다")
    void wrongStatus() {
        when(advertisementRepository.existsById(10L)).thenReturn(true);

        assertThrows(AdvertisementNotBannedException.class, () -> advertisementUpdater.unban(10L));
        assertThrows(AdvertisementNotPausedException.class, () -> advertisementUpdater.resume(10L));
    }
}
