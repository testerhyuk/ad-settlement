package io.github.hyuk.adsettlement.account.implement;

import io.github.hyuk.adsettlement.account.business.model.AccountInfo;
import io.github.hyuk.adsettlement.account.exception.LoginFailedException;
import io.github.hyuk.adsettlement.account.persistence.AccountRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AccountAuthenticator {
    private final AccountRepository accountRepository;
    private final PasswordHasher passwordHasher;

    // 어느 쪽이 틀렸는지 알려주면 어떤 아이디가 있는지 알아낼 수 있어, 같은 예외를 던진다
    public AccountInfo authenticate(String loginId, String password) {
        return accountRepository.findByLoginId(loginId)
                .filter(account -> passwordHasher.matches(password, account.getPasswordHash()))
                .map(AccountMapper::toInfo)
                .orElseThrow(() -> new LoginFailedException("아이디 또는 비밀번호가 올바르지 않습니다."));
    }
}
