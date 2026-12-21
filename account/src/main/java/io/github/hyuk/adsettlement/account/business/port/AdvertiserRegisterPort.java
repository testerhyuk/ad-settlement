package io.github.hyuk.adsettlement.account.business.port;

public interface AdvertiserRegisterPort {
    // 등록한 광고주의 ID를 돌려준다
    Long register(String advertiserName, String businessRegistrationNumber);
}
