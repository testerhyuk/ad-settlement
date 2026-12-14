package io.github.hyuk.adsettlement.advertising.business;

import io.github.hyuk.adsettlement.advertising.implement.AdvertisementBudgetUpdater;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

@ExtendWith({MockitoExtension.class, OutputCaptureExtension.class})
@DisplayName("광고 예산 서비스 테스트")
class AdvertisementBudgetServiceTest {

    private static final String RESTORE_LOG = "advertisement budget restored. advertisementId=10, restoreAmount=250";

    @Mock
    private AdvertisementBudgetUpdater advertisementBudgetUpdater;

    @InjectMocks
    private AdvertisementBudgetService advertisementBudgetService;

    // 단위 테스트에는 실제 트랜잭션이 없으므로, 트랜잭션 동기화만 직접 켜서 커밋·롤백 시점을 흉내 낸다
    @BeforeEach
    void setUp() {
        TransactionSynchronizationManager.initSynchronization();
    }

    @AfterEach
    void tearDown() {
        TransactionSynchronizationManager.clearSynchronization();
    }

    @Test
    @DisplayName("예산 차감은 Updater의 갱신 행 수를 그대로 반환")
    void deduct() {
        // given
        when(advertisementBudgetUpdater.deduct(10L, new BigDecimal("1.5"))).thenReturn(1);

        // when
        int deducted = advertisementBudgetService.deduct(10L, new BigDecimal("1.5"));

        // then
        assertEquals(1, deducted);
    }

    @Test
    @DisplayName("예산 복구 로그는 커밋 전에는 찍히지 않고 커밋 후에 찍힌다")
    void restoreLogAfterCommit(CapturedOutput output) {
        // when
        advertisementBudgetService.restore(10L, new BigDecimal("250"));

        // then
        verify(advertisementBudgetUpdater).restore(10L, new BigDecimal("250"));
        assertThat(output).doesNotContain(RESTORE_LOG);

        TransactionSynchronizationManager.getSynchronizations()
                .forEach(TransactionSynchronization::afterCommit);

        assertThat(output).contains(RESTORE_LOG);
    }

    @Test
    @DisplayName("트랜잭션이 롤백되면 예산 복구 로그가 찍히지 않는다")
    void restoreLogNotWrittenOnRollback(CapturedOutput output) {
        // when
        advertisementBudgetService.restore(10L, new BigDecimal("250"));

        TransactionSynchronizationManager.getSynchronizations()
                .forEach(sync -> sync.afterCompletion(TransactionSynchronization.STATUS_ROLLED_BACK));

        // then
        assertThat(output).doesNotContain(RESTORE_LOG);
    }

    @Test
    @DisplayName("Updater에서 복구가 실패하면 커밋 후 로그 예약도 하지 않는다")
    void restoreFailureRegistersNothing() {
        // given
        doThrow(new IllegalArgumentException("복구 금액은 0보다 커야 합니다."))
                .when(advertisementBudgetUpdater).restore(10L, BigDecimal.ZERO);

        // when
        try {
            advertisementBudgetService.restore(10L, BigDecimal.ZERO);
        } catch (IllegalArgumentException ignored) {
        }

        // then
        assertThat(TransactionSynchronizationManager.getSynchronizations()).isEmpty();
    }
}
