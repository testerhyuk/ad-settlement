package io.github.hyuk.adsettlement.advertising.persistence.enums;

/**
 * 광고 카테고리 (민감한 카테고리만 둔다)
 * - 퍼블리셔의 차단 카테고리(BlockedCategory)와 같은 값이다. 공통 모듈을 두지 않고 모듈마다 각자 enum으로 둔다
 * - 값을 바꾸면 advertisement 테이블의 CHECK 제약(ck_advertisement_categories_values)도 함께 바꾼다
 */
public enum AdvertisementCategory {
    /** 도박, 베팅 (복권, 소셜 카지노 포함) */
    GAMBLING,

    /** 성인 */
    ADULT,

    /** 주류 */
    ALCOHOL,

    /** 담배, 전자담배 */
    TOBACCO,

    /** 데이트, 만남 */
    DATING,

    /** 정치 */
    POLITICS,

    /** 종교 */
    RELIGION,

    /** 고수익 보장, 투기성 재테크 */
    GET_RICH_QUICK,

    /** 다이어트, 체중 감량 */
    WEIGHT_LOSS,

    /** 성형, 미용 시술 */
    COSMETIC_PROCEDURES
}
