package io.github.hyuk.adsettlement.publisher.persistence.enums;

/**
 * 퍼블리셔 사이트의 주제. 1~2개를 고른다.
 * 비딩이 광고 주제와 비교해 맞는 광고의 순위를 올릴 때 쓴다. 광고를 막는 {@link BlockedCategory}와는 별개다.
 * 광고 쪽(advertising)도 같은 목록을 각자 enum으로 둔다. 값을 추가하거나 바꾸면
 * publisher.topics의 CHECK 제약(ck_publisher_topics_values)도 마이그레이션 하나로 함께 바꾼다.
 */
public enum PublisherTopic {
    /** 스포츠 */
    SPORTS,

    /** 패션, 뷰티 */
    FASHION_BEAUTY,

    /** 음식 */
    FOOD,

    /** 여행 */
    TRAVEL,

    /** IT, 기술 */
    TECH,

    /** 게임 */
    GAME,

    /** 금융 */
    FINANCE,

    /** 교육 */
    EDUCATION,

    /** 건강 */
    HEALTH,

    /** 집, 가족 */
    HOME_FAMILY,

    /** 자동차 */
    AUTO,

    /** 연예, 오락 */
    ENTERTAINMENT,

    /** 종합 (특정 주제가 없는 사이트) */
    GENERAL
}
