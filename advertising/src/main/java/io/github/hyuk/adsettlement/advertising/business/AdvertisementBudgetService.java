package io.github.hyuk.adsettlement.advertising.business;

import io.github.hyuk.adsettlement.advertising.implement.AdvertisementBudgetUpdater;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.math.BigDecimal;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class AdvertisementBudgetService {
    private final AdvertisementBudgetUpdater advertisementBudgetUpdater;

    public int deduct(Long advertisementId, BigDecimal deductionAmount) {
        return advertisementBudgetUpdater.deduct(advertisementId, deductionAmount);
    }

    /**
     * 광고 예산 복구 (CPA 선차감 예약 환불)
     * - 호출한 쪽의 트랜잭션(환불 배치의 chunk 트랜잭션)에 참여한다
     * - 복구 금액은 양수만 허용한다. 0 이하는 호출 쪽 버그이므로 바로 실패시킨다
     * - 갱신된 행이 1이 아니면 예외를 던져 트랜잭션 전체(예약 상태 변경 포함)를 롤백시킨다
     */
    public void restore(Long advertisementId, BigDecimal restoreAmount) {
        advertisementBudgetUpdater.restore(advertisementId, restoreAmount);

        // 복구 로그는 트랜잭션이 커밋된 뒤에만 남긴다
        // - 이 메서드는 환불 배치의 chunk 트랜잭션에 참여하므로, 여기서 바로 찍으면
        //   같은 chunk의 다른 작업이 실패해 롤백됐을 때 "복구됨" 로그만 남고 실제로는 복구되지 않은 상태가 된다
        // - 롤백되면 등록한 콜백이 버려져 로그가 찍히지 않는다
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                log.info("advertisement budget restored. advertisementId={}, restoreAmount={}",
                        advertisementId, restoreAmount);
            }
        });
    }
}
