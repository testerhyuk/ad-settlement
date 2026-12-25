package io.github.hyuk.adsettlement.account.business.model;

import java.io.Serializable;

/**
 * 로그인한 계정 (세션에 저장하는 값)
 * - advertiserId는 광고주, publisherId는 퍼블리셔일 때만 값이 있다
 */
public record LoginAccount(
        Long accountId,
        String loginId,
        String role,
        Long advertiserId,
        Long publisherId
) implements Serializable {
    /** 세션에 저장할 때 쓰는 이름 */
    public static final String SESSION_KEY = "loginAccount";

    public static LoginAccount from(AccountInfo accountInfo) {
        return new LoginAccount(
                accountInfo.accountId(),
                accountInfo.loginId(),
                accountInfo.role(),
                accountInfo.advertiserId(),
                accountInfo.publisherId()
        );
    }
}
