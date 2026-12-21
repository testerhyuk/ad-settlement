package io.github.hyuk.adsettlement.account.presentation.dto;

import io.github.hyuk.adsettlement.account.business.model.AccountResponseModel;
import io.github.hyuk.adsettlement.account.business.model.LoginAccount;

public record AccountResponse(
        Long accountId,
        String loginId,
        String role,
        Long advertiserId,
        Long publisherId
) {
    public static AccountResponse from(AccountResponseModel account) {
        return new AccountResponse(
                account.accountId(),
                account.loginId(),
                account.role(),
                account.advertiserId(),
                account.publisherId()
        );
    }

    public static AccountResponse from(LoginAccount account) {
        return new AccountResponse(
                account.accountId(),
                account.loginId(),
                account.role(),
                account.advertiserId(),
                account.publisherId()
        );
    }
}
