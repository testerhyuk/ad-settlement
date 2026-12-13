package io.github.hyuk.adsettlement.publisher.persistence.enums;

public enum AdPlacementStatus {
    /** 광고를 노출하는 지면 */
    ACTIVE,

    /** 광고를 노출하지 않는 지면. 광고 요청은 409로 거절한다. */
    INACTIVE
}
