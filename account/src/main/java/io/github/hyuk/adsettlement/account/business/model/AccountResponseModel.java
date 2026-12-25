package io.github.hyuk.adsettlement.account.business.model;

import java.time.Instant;

public record AccountResponseModel(
        Long accountId,
        String loginId,
        String role,
        Long advertiserId,
        Long publisherId,
        Instant createdAt
) {
    public static AccountResponseModel from(AccountInfo accountInfo) {
        return new AccountResponseModel(
                accountInfo.accountId(),
                accountInfo.loginId(),
                accountInfo.role(),
                accountInfo.advertiserId(),
                accountInfo.publisherId(),
                accountInfo.createdAt()
        );
    }
}
