package io.github.hyuk.adsettlement.account.implement;

import io.github.hyuk.adsettlement.account.business.model.AccountInfo;
import io.github.hyuk.adsettlement.account.exception.DuplicateLoginIdException;
import io.github.hyuk.adsettlement.account.exception.LoginFailedException;
import io.github.hyuk.adsettlement.account.persistence.Account;
import io.github.hyuk.adsettlement.account.persistence.AccountRepository;
import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import java.sql.SQLException;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** 계정 저장(AccountAppender)과 로그인 확인(AccountAuthenticator)은 실제 BCrypt로 함께 확인한다 */
@ExtendWith(MockitoExtension.class)
class AccountAuthenticatorTest {
    private static final String LOGIN_ID = "shop01";
    private static final String PASSWORD = "password1!";

    @Mock
    private AccountRepository accountRepository;

    private AccountAppender accountAppender;
    private AccountAuthenticator accountAuthenticator;

    @BeforeEach
    void setUp() {
        PasswordHasher passwordHasher = new PasswordHasher();

        accountAppender = new AccountAppender(accountRepository, passwordHasher);
        accountAuthenticator = new AccountAuthenticator(accountRepository, passwordHasher);
    }

    @Test
    @DisplayName("비밀번호를 암호화해서 저장하고, 저장한 값으로 로그인된다")
    void appendAndAuthenticate() {
        // given
        Account saved = append();

        assertNotEquals(PASSWORD, saved.getPasswordHash());
        when(accountRepository.findByLoginId(LOGIN_ID)).thenReturn(Optional.of(saved));

        // when
        AccountInfo accountInfo = accountAuthenticator.authenticate(LOGIN_ID, PASSWORD);

        // then
        assertEquals("ADVERTISER", accountInfo.role());
        assertEquals(1L, accountInfo.advertiserId());
        assertNull(accountInfo.publisherId());
    }

    @Test
    @DisplayName("없는 아이디와 틀린 비밀번호는 같은 메시지로 거절한다")
    void authenticateFailed() {
        // given
        Account saved = append();

        when(accountRepository.findByLoginId(LOGIN_ID)).thenReturn(Optional.of(saved));
        when(accountRepository.findByLoginId("nobody")).thenReturn(Optional.empty());

        // when
        LoginFailedException wrongPassword = assertThrows(
                LoginFailedException.class,
                () -> accountAuthenticator.authenticate(LOGIN_ID, "wrong-password")
        );
        LoginFailedException unknownId = assertThrows(
                LoginFailedException.class,
                () -> accountAuthenticator.authenticate("nobody", PASSWORD)
        );

        // then
        assertEquals(wrongPassword.getMessage(), unknownId.getMessage());
    }

    @Test
    @DisplayName("동시에 가입해 아이디 제약에 걸리면 중복 예외로 바꾸고, 다른 제약은 그대로 던진다")
    void appendConstraintViolation() {
        // given
        when(accountRepository.saveAndFlush(any()))
                .thenThrow(violationOf("uk_account_login_id"))
                .thenThrow(violationOf("uk_account_advertiser_id"));

        // when & then
        assertThrows(
                DuplicateLoginIdException.class,
                () -> accountAppender.appendAdvertiser(LOGIN_ID, PASSWORD, 1L)
        );
        assertThrows(
                DataIntegrityViolationException.class,
                () -> accountAppender.appendAdvertiser(LOGIN_ID, PASSWORD, 1L)
        );
    }

    private Account append() {
        when(accountRepository.saveAndFlush(any())).thenAnswer(invocation -> invocation.getArgument(0));

        accountAppender.appendAdvertiser(LOGIN_ID, PASSWORD, 1L);

        ArgumentCaptor<Account> captor = ArgumentCaptor.forClass(Account.class);
        verify(accountRepository).saveAndFlush(captor.capture());

        return captor.getValue();
    }

    private DataIntegrityViolationException violationOf(String constraintName) {
        return new DataIntegrityViolationException(
                "제약 위반",
                new ConstraintViolationException("제약 위반", new SQLException(), constraintName)
        );
    }
}
