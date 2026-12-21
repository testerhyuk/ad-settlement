package io.github.hyuk.adsettlement.account.implement;

import io.github.hyuk.adsettlement.account.exception.DuplicateLoginIdException;
import io.github.hyuk.adsettlement.account.persistence.AccountRepository;
import io.github.hyuk.adsettlement.account.persistence.enums.AccountRole;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AccountReader {
    private final AccountRepository accountRepository;

    public void validateNotExists(String loginId) {
        if (accountRepository.existsByLoginId(loginId)) {
            throw new DuplicateLoginIdException("이미 사용 중인 아이디입니다.");
        }
    }

    public boolean existsAdmin() {
        return accountRepository.existsByRole(AccountRole.ADMIN);
    }
}
