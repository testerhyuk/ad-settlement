package io.github.hyuk.adsettlement.advertising.implement;

import io.github.hyuk.adsettlement.advertising.exception.AdvertisementNotFoundException;
import io.github.hyuk.adsettlement.advertising.persistence.AdvertisementRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("광고 예산 갱신 테스트")
class AdvertisementBudgetUpdaterTest {

    @Mock
    private AdvertisementRepository advertisementRepository;

    @InjectMocks
    private AdvertisementBudgetUpdater advertisementBudgetUpdater;

    @Test
    @DisplayName("예산 차감은 갱신된 행 수를 반환")
    void deduct() {
        // given
        when(advertisementRepository.deductBudget(10L, new BigDecimal("1.5"))).thenReturn(1);

        // when
        int deducted = advertisementBudgetUpdater.deduct(10L, new BigDecimal("1.5"));

        // then
        assertEquals(1, deducted);
    }

    @Test
    @DisplayName("예산 복구 성공")
    void restoreSuccess() {
        // given
        BigDecimal restoreAmount = new BigDecimal("250.000");

        when(advertisementRepository.restoreBudget(10L, restoreAmount)).thenReturn(1);

        // when
        advertisementBudgetUpdater.restore(10L, restoreAmount);

        // then
        verify(advertisementRepository).restoreBudget(10L, restoreAmount);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"0", "0.000", "-1"})
    @DisplayName("복구 금액이 없거나 0 이하면 예외가 발생하고 예산을 바꾸지 않는다")
    void restoreInvalidAmount(BigDecimal restoreAmount) {
        // when & then
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> advertisementBudgetUpdater.restore(10L, restoreAmount)
        );

        assertTrue(exception.getMessage().contains("advertisementId=10"));
        verifyNoInteractions(advertisementRepository);
    }

    @Test
    @DisplayName("존재하지 않는 광고의 예산을 복구하면 광고 ID가 담긴 예외 발생")
    void restoreNotFound() {
        // given
        when(advertisementRepository.restoreBudget(eq(999L), any(BigDecimal.class))).thenReturn(0);

        // when & then
        AdvertisementNotFoundException exception = assertThrows(
                AdvertisementNotFoundException.class,
                () -> advertisementBudgetUpdater.restore(999L, new BigDecimal("250"))
        );

        assertTrue(exception.getMessage().contains("advertisementId=999"));
    }
}
