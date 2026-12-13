package io.github.hyuk.adsettlement.publisher.persistence.enums;

/**
 * 퍼블리셔 상태.
 * 상태 관리는 퍼블리셔 팀 책임이고, 우리는 읽기만 한다.
 * 광고 요청 검증은 VERIFIED만 통과시킨다.
 */
public enum PublisherStatus {
    /**
     * 사이트 소유 확인 대기.
     * 등록 직후의 상태다. 광고 요청은 409로 거절한다.
     */
    PENDING,

    /**
     * 사이트 소유 확인 완료.
     * 광고 요청을 받을 수 있는 유일한 상태다.
     */
    VERIFIED,

    /**
     * 정지.
     * 광고 요청은 409로 거절한다. 관리자가 해제해야만 다른 상태로 바뀐다.
     */
    SUSPENDED
}
