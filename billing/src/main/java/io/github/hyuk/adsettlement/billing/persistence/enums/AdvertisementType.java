package io.github.hyuk.adsettlement.billing.persistence.enums;

public enum AdvertisementType {
    /**
     * 구매형
     * - 구매가 발생할 때마다 CPA 과금한다 (EVERY)
     * - 한 노출당 최대 과금 횟수는 billing.conversion.purchase-max-billing-count로 제한한다
     */
    PURCHASE,

    /**
     * 회원 가입형
     * - 회원가입 시 한 번만 CPA 과금한다 (ONE)
     */
    SIGN_UP,

    /**
     * 문의 및 상담형
     * - 문의 및 상담 시 한 번만 CPA 과금한다 (ONE)
     */
    LEAD
}
