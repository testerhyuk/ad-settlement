package io.github.hyuk.adsettlement.advertising.persistence.enums;

/**
 * 광고 주제. 1~2개를 고른다.
 * - 비딩이 퍼블리셔 주제와 비교해 맞는 광고의 순위를 올릴 때 쓴다. 광고를 막는 {@link AdvertisementCategory}와는 별개다
 * - 퍼블리셔 주제(PublisherTopic)와 같은 값이다. 공통 모듈을 두지 않고 모듈마다 각자 enum으로 둔다
 * - 값을 바꾸면 advertisement 테이블의 CHECK 제약(ck_advertisement_topics_values)과 퍼블리셔 쪽도 함께 바꾼다
 */
public enum AdvertisementTopic {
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

    /** 종합 (맞는 주제가 없는 광고) */
    GENERAL
}
