package io.github.hyuk.adsettlement.advertising.persistence.enums;

/**
 * 소재 크기 (IAB 표준)
 * - 광고 지면 크기(AdPlacementImageSize)와 같은 값이다. 공통 모듈을 두지 않고 모듈마다 각자 enum으로 둔다
 * - 값을 바꾸면 creative 테이블의 CHECK 제약(ck_creative_size)도 함께 바꾼다
 */
public enum CreativeSize {
    // 300×250
    MEDIUM_RECTANGLE,

    // 728×90
    LEADERBOARD,

    // 160×600
    WIDE_SKYSCRAPER,

    // 320×50
    MOBILE_BANNER
}
