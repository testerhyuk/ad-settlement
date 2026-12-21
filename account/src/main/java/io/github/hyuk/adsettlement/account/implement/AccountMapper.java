package io.github.hyuk.adsettlement.account.implement;

import io.github.hyuk.adsettlement.account.business.model.AccountInfo;
import io.github.hyuk.adsettlement.account.persistence.Account;

final class AccountMapper {
    private AccountMapper() {}

    // 비밀번호는 implement 밖으로 넘기지 않는다
    static AccountInfo toInfo(Account account) {
        return new AccountInfo(
                account.getAccountId(),
                account.getLoginId(),
                account.getRole().name(),
                account.getAdvertiserId(),
                account.getPublisherId(),
                account.getCreatedAt()
        );
    }
}
