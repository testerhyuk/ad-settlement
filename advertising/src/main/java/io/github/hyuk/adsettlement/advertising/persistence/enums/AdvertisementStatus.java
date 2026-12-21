package io.github.hyuk.adsettlement.advertising.persistence.enums;

public enum AdvertisementStatus {
    ACTIVE, // 활성 광고
    PAUSED, // 일시 중지된 광고
    ENDED, // 종료된 광고
    SCHEDULED, // 일정 기간 이후 활성화 될 광고
    SUSPENDED, // 과금 5번 연속 실패로 정지된 광고
    BANNED // 약관 위반으로 관리자가 중지한 광고
}
