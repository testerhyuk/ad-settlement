package io.github.hyuk.adsettlement.publisher.persistence.enums;

/**
 * 퍼블리셔가 차단할 수 있는 광고 카테고리.
 * 합법이지만 민감한 주제만 둔다. AdSense의 민감한 카테고리와 IAB 콘텐츠 분류의 민감 주제를 참고했다.
 * 일반 광고(패션, 여행 등)는 카테고리로 막을 일이 거의 없고, 경쟁사 광고는 광고주 도메인 차단으로 막는다.
 * 불법 광고(불법 도박 등)는 퍼블리셔 선택과 상관없이 광고 심사에서 거른다.
 * 광고 쪽(advertising)도 같은 목록을 각자 enum으로 둔다. 값을 추가하거나 바꾸면
 * {publisher.blocked_categories}의 CHECK 제약({ck_publisher_blocked_categories_values})도
 * 마이그레이션 하나로 함께 바꾼다.
 */
public enum BlockedCategory {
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
