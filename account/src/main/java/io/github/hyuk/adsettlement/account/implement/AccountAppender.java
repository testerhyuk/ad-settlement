package io.github.hyuk.adsettlement.account.implement;

import io.github.hyuk.adsettlement.account.business.model.AccountInfo;
import io.github.hyuk.adsettlement.account.exception.DuplicateLoginIdException;
import io.github.hyuk.adsettlement.account.persistence.Account;
import io.github.hyuk.adsettlement.account.persistence.AccountRepository;
import lombok.RequiredArgsConstructor;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AccountAppender {
    private static final String UNIQUE_LOGIN_ID_CONSTRAINT = "uk_account_login_id";

    private final AccountRepository accountRepository;
    private final PasswordHasher passwordHasher;

    public AccountInfo appendAdvertiser(String loginId, String password, Long advertiserId) {
        return save(Account.createAdvertiser(loginId, passwordHasher.hash(password), advertiserId));
    }

    public AccountInfo appendPublisher(String loginId, String password, Long publisherId) {
        return save(Account.createPublisher(loginId, passwordHasher.hash(password), publisherId));
    }

    public AccountInfo appendAdmin(String loginId, String password) {
        return save(Account.createAdmin(loginId, passwordHasher.hash(password)));
    }

    // 같은 아이디로 동시에 가입하면 중복 확인을 둘 다 통과할 수 있어, DB 제약 위반도 중복으로 처리한다
    private AccountInfo save(Account account) {
        try {
            Account savedAccount = accountRepository.saveAndFlush(account);

            return AccountMapper.toInfo(savedAccount);
        } catch (DataIntegrityViolationException exception) {
            if (isViolationOf(exception)) {
                throw new DuplicateLoginIdException("이미 사용 중인 아이디입니다.");
            }

            throw exception;
        }
    }

    private boolean isViolationOf(Throwable ex) {
        while (ex != null) {
            if (ex instanceof ConstraintViolationException exception) {
                return UNIQUE_LOGIN_ID_CONSTRAINT.equals(exception.getConstraintName());
            }

            ex = ex.getCause();
        }

        return false;
    }
}
