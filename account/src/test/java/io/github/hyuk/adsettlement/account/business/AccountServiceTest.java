package io.github.hyuk.adsettlement.account.business;

import io.github.hyuk.adsettlement.account.business.model.AccountInfo;
import io.github.hyuk.adsettlement.account.business.model.AccountResponseModel;
import io.github.hyuk.adsettlement.account.business.model.LoginAccount;
import io.github.hyuk.adsettlement.account.business.port.AdvertiserRegisterPort;
import io.github.hyuk.adsettlement.account.business.port.PublisherRegisterPort;
import io.github.hyuk.adsettlement.account.business.properties.AdminAccountProperties;
import io.github.hyuk.adsettlement.account.exception.DuplicateLoginIdException;
import io.github.hyuk.adsettlement.account.implement.AccountAppender;
import io.github.hyuk.adsettlement.account.implement.AccountAuthenticator;
import io.github.hyuk.adsettlement.account.implement.AccountReader;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.SortedSet;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AccountServiceTest {
    private static final String PASSWORD = "password1!";
    private static final Instant CREATED_AT = Instant.parse("2026-12-21T09:00:00Z");
    private static final SortedSet<String> TOPICS = new TreeSet<>(List.of("SPORTS"));

    @Mock
    private AccountReader accountReader;

    @Mock
    private AccountAppender accountAppender;

    @Mock
    private AccountAuthenticator accountAuthenticator;

    @Mock
    private AdvertiserRegisterPort advertiserRegisterPort;

    @Mock
    private PublisherRegisterPort publisherRegisterPort;

    @InjectMocks
    private AccountService accountService;

    @Test
    @DisplayName("광고주 회원가입: 등록된 광고주의 ID로 계정을 만든다")
    void signupAdvertiser() {
        // given
        when(advertiserRegisterPort.register("A", "1234567890")).thenReturn(7L);
        when(accountAppender.appendAdvertiser("shop01", PASSWORD, 7L))
                .thenReturn(new AccountInfo(1L, "shop01", "ADVERTISER", 7L, null, CREATED_AT));

        // when
        AccountResponseModel response = accountService.signupAdvertiser("shop01", PASSWORD, "A", "1234567890");

        // then
        assertEquals(1L, response.accountId());
        assertEquals("ADVERTISER", response.role());
        assertEquals(7L, response.advertiserId());
    }

    @Test
    @DisplayName("퍼블리셔 회원가입: 등록된 퍼블리셔의 ID로 계정을 만든다")
    void signupPublisher() {
        // given
        SortedSet<String> empty = new TreeSet<>();

        when(publisherRegisterPort.register("뉴스", "https://test.com", TOPICS, empty, empty)).thenReturn(8L);
        when(accountAppender.appendPublisher("news01", PASSWORD, 8L))
                .thenReturn(new AccountInfo(2L, "news01", "PUBLISHER", null, 8L, CREATED_AT));

        // when
        AccountResponseModel response = accountService.signupPublisher(
                "news01", PASSWORD, "뉴스", "https://test.com", TOPICS, empty, empty
        );

        // then
        assertEquals("PUBLISHER", response.role());
        assertEquals(8L, response.publisherId());
    }

    @Test
    @DisplayName("아이디가 중복이면 광고주도 퍼블리셔도 등록하지 않는다")
    void signupWithDuplicateLoginId() {
        // given
        doThrow(new DuplicateLoginIdException("이미 사용 중인 아이디입니다."))
                .when(accountReader).validateNotExists("shop01");

        // when & then
        assertThrows(
                DuplicateLoginIdException.class,
                () -> accountService.signupAdvertiser("shop01", PASSWORD, "A", "1234567890")
        );
        assertThrows(
                DuplicateLoginIdException.class,
                () -> accountService.signupPublisher(
                        "shop01", PASSWORD, "뉴스", "https://test.com", TOPICS, new TreeSet<>(), new TreeSet<>()
                )
        );

        verifyNoInteractions(advertiserRegisterPort, publisherRegisterPort, accountAppender);
    }

    @Test
    @DisplayName("로그인하면 세션에 넣을 계정 정보를 돌려준다")
    void login() {
        // given
        when(accountAuthenticator.authenticate("shop01", PASSWORD))
                .thenReturn(new AccountInfo(1L, "shop01", "ADVERTISER", 7L, null, CREATED_AT));

        // when
        LoginAccount loginAccount = accountService.login("shop01", PASSWORD);

        // then
        assertEquals(new LoginAccount(1L, "shop01", "ADVERTISER", 7L, null), loginAccount);
    }

    @Test
    @DisplayName("관리자가 없으면 만들고, 이미 있으면 만들지 않는다")
    void createAdminIfAbsent() {
        // given
        when(accountReader.existsAdmin()).thenReturn(false, true);
        when(accountAppender.appendAdmin("admin", PASSWORD))
                .thenReturn(new AccountInfo(3L, "admin", "ADMIN", null, null, CREATED_AT));

        // when
        accountService.createAdminIfAbsent("admin", PASSWORD);
        accountService.createAdminIfAbsent("admin", PASSWORD);

        // then
        verify(accountAppender, times(1)).appendAdmin(anyString(), anyString());
    }

    @Test
    @DisplayName("관리자 설정이 비어 있으면 만들지 않고, 둘 다 있으면 만든다")
    void initializeAdmin() {
        // given
        AccountService mockService = mock(AccountService.class);

        // when & then: 하나라도 비어 있음
        new AdminAccountInitializer(mockService, new AdminAccountProperties("", "")).run(null);
        new AdminAccountInitializer(mockService, new AdminAccountProperties("admin", null)).run(null);

        verifyNoInteractions(mockService);

        // when & then: 둘 다 있음
        new AdminAccountInitializer(mockService, new AdminAccountProperties("admin", PASSWORD)).run(null);

        verify(mockService).createAdminIfAbsent("admin", PASSWORD);
    }
}
