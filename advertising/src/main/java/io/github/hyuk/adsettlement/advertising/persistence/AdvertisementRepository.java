package io.github.hyuk.adsettlement.advertising.persistence;

import io.github.hyuk.adsettlement.advertising.persistence.enums.AdvertisementType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Repository
public interface AdvertisementRepository extends JpaRepository<Advertisement, Long> {
    boolean existsByAdvertiserIdAndAdvertisementName(
            Long advertiserId,
            String advertisementName
    );

    List<Advertisement> findAllByAdvertiserId(Long advertiserId);

    /*
        1. 광고 상태 확인
        - 광고 상태가 ACTIVE여야 한다.

        2. 광고 집행 기간 확인
        - 현재 시점이 광고 시작일과 종료일 사이여야 한다.

        3. 최소 잔여 예산 확인
        - 광고 타입별 최대 과금 가능 금액을 고려해 최소 잔여 예산을 충족해야 한다.
        - PURCHASE: (노출단가 / 1000) + (전환단가 × 최대 전환 과금 횟수)
          -> 최대 전환 과금 횟수는 billing.conversion.purchase-max-billing-count 설정값 (현재 5, 데이터가 없어서 임의로 설정함)
        - SIGN_UP, LEAD: (노출단가 / 1000) + 전환단가

        4. 최종 후보 목록 반환
        - 위 조건을 모두 통과한 광고만 최종 후보 목록에 포함한다.
     */
    @Query("""
    SELECT a
    FROM Advertisement a
    WHERE a.status =
        io.github.hyuk.adsettlement.advertising.persistence.enums.AdvertisementStatus.ACTIVE
      AND :now BETWEEN a.startedAt AND a.expiredAt
      AND a.budgetAmount >=
          CASE
              WHEN a.advertisementType =
                  io.github.hyuk.adsettlement.advertising.persistence.enums.AdvertisementType.PURCHASE
                  THEN (a.impressionPrice / 1000) + (a.conversionPrice * :purchaseMaxBillingCount)
              ELSE (a.impressionPrice / 1000) + a.conversionPrice
          END
    """)
    List<Advertisement> findCandidates(
            @Param("now") Instant now,
            @Param("purchaseMaxBillingCount") int purchaseMaxBillingCount
    );

    @Modifying
    @Query(value = """
    UPDATE advertisement
    SET budget_amount = budget_amount - :deductionAmount
    WHERE advertisement_id = :advertisementId
    """, nativeQuery = true)
    int deductBudget(
            @Param("advertisementId") Long advertisementId,
            @Param("deductionAmount") BigDecimal deductionAmount
    );

    // CPA 선차감 예약 환불 시 예산 복구
    // - 읽고 더해서 저장하지 않고, DB에서 원자적으로 더해 동시 차감과 섞여도 금액이 틀어지지 않는다
    @Modifying
    @Query(value = """
    UPDATE advertisement
    SET budget_amount = budget_amount + :restoreAmount
    WHERE advertisement_id = :advertisementId
    """, nativeQuery = true)
    int restoreBudget(
            @Param("advertisementId") Long advertisementId,
            @Param("restoreAmount") BigDecimal restoreAmount
    );

    @Modifying
    @Query("""
    UPDATE Advertisement a
    SET a.status =
        io.github.hyuk.adsettlement.advertising.persistence.enums.AdvertisementStatus.SUSPENDED
    WHERE a.advertisementId = :advertisementId
        AND a.status = io.github.hyuk.adsettlement.advertising.persistence.enums.AdvertisementStatus.ACTIVE
    """)
    int suspend(
            @Param("advertisementId") Long advertisementId
    );

    // 광고 중지, 해제, 재개
    // - 엔티티를 읽어서 저장하면 그 사이 차감된 예산을 옛날 값으로 덮어쓸 수 있어, 상태만 UPDATE한다
    @Modifying
    @Query("""
    UPDATE Advertisement a
    SET a.status = io.github.hyuk.adsettlement.advertising.persistence.enums.AdvertisementStatus.BANNED
    WHERE a.advertisementId = :advertisementId
    """)
    int ban(
            @Param("advertisementId") Long advertisementId
    );

    @Modifying
    @Query("""
    UPDATE Advertisement a
    SET a.status = io.github.hyuk.adsettlement.advertising.persistence.enums.AdvertisementStatus.PAUSED
    WHERE a.advertisementId = :advertisementId
        AND a.status = io.github.hyuk.adsettlement.advertising.persistence.enums.AdvertisementStatus.BANNED
    """)
    int unban(
            @Param("advertisementId") Long advertisementId
    );

    @Modifying
    @Query("""
    UPDATE Advertisement a
    SET a.status = io.github.hyuk.adsettlement.advertising.persistence.enums.AdvertisementStatus.ACTIVE
    WHERE a.advertisementId = :advertisementId
        AND a.status = io.github.hyuk.adsettlement.advertising.persistence.enums.AdvertisementStatus.PAUSED
    """)
    int resume(
            @Param("advertisementId") Long advertisementId
    );
}
