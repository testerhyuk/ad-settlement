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
        아래 조건을 모두 통과한 광고만 후보로 조회한다.

        1. 광고 상태 확인
        - 광고 상태가 ACTIVE여야 한다.

        2. 광고주 상태 확인
        - 광고주 상태가 ACTIVE여야 한다. 차단된 광고주의 광고는 모두 제외한다.

        3. 광고 집행 기간 확인
        - 현재 시점이 광고 시작일과 종료일 사이여야 한다.

        4. 최소 잔여 예산 확인
        - 모든 광고 타입: (노출단가 / 1000) + 전환단가 이상이어야 한다.

        5. 차단 카테고리 확인
        - 광고 카테고리가 퍼블리셔의 차단 카테고리와 하나라도 겹치면 제외한다.
        - 카테고리가 없는 광고는 통과한다.
        - 배열 겹침(&&)은 JPQL로 쓰기 어려워 네이티브 쿼리를 쓴다.
        - blockedCategories는 배열 하나로 넘겨야 하므로 List가 아니라 String[]로 받는다.

        6. 소재 확인
        - 요청한 지면의 형식과 크기에 맞는 소재가 하나라도 있어야 한다.
     */
    @Query(value = """
    SELECT a.*
     FROM advertisement a
     JOIN advertiser adv ON adv.advertiser_id = a.advertiser_id
     WHERE a.status = 'ACTIVE'
       AND adv.status = 'ACTIVE'                                  -- 차단된 광고주 제외
       AND :now BETWEEN a.started_at AND a.expired_at
       AND a.budget_amount >= a.impression_price / 1000 + a.conversion_price   -- 최소 예산 통일
       AND NOT (a.categories && CAST(:blockedCategories AS text[]))           -- 차단 카테고리 제외
       AND EXISTS (                                               -- 맞는 소재가 하나라도 있는 광고
           SELECT 1 FROM creative c
           WHERE c.advertisement_id = a.advertisement_id
             AND c.format IN (:formats)
             AND c.size IN (:sizes)
       )
    """, nativeQuery = true)
    List<Advertisement> findCandidates(
            @Param("now") Instant now,
            @Param("blockedCategories") String[] blockedCategories,
            @Param("formats") List<String> formats,
            @Param("sizes") List<String> sizes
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
