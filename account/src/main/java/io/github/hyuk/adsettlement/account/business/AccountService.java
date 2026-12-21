package io.github.hyuk.adsettlement.account.business;

import io.github.hyuk.adsettlement.account.business.model.AccountInfo;
import io.github.hyuk.adsettlement.account.business.model.AccountResponseModel;
import io.github.hyuk.adsettlement.account.business.model.LoginAccount;
import io.github.hyuk.adsettlement.account.business.port.AdvertiserRegisterPort;
import io.github.hyuk.adsettlement.account.business.port.PublisherRegisterPort;
import io.github.hyuk.adsettlement.account.implement.AccountAppender;
import io.github.hyuk.adsettlement.account.implement.AccountAuthenticator;
import io.github.hyuk.adsettlement.account.implement.AccountReader;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.SortedSet;

@Slf4j
@Service
@RequiredArgsConstructor
public class AccountService {
    private final AccountReader accountReader;
    private final AccountAppender accountAppender;
    private final AccountAuthenticator accountAuthenticator;
    private final AdvertiserRegisterPort advertiserRegisterPort;
    private final PublisherRegisterPort publisherRegisterPort;

    // 광고주 회원가입
    // - 광고주 등록과 계정 생성을 한 트랜잭션으로 묶어, 계정 생성에 실패하면 광고주 등록도 취소된다
    @Transactional
    public AccountResponseModel signupAdvertiser(
            String loginId,
            String password,
            String advertiserName,
            String businessRegistrationNumber
    ) {
        accountReader.validateNotExists(loginId);

        Long advertiserId = advertiserRegisterPort.register(advertiserName, businessRegistrationNumber);

        AccountInfo accountInfo = accountAppender.appendAdvertiser(loginId, password, advertiserId);

        log.info("광고주 회원가입. accountId={}, advertiserId={}", accountInfo.accountId(), accountInfo.advertiserId());

        return AccountResponseModel.from(accountInfo);
    }

    // 퍼블리셔 회원가입
    @Transactional
    public AccountResponseModel signupPublisher(
            String loginId,
            String password,
            String publisherName,
            String siteUrl,
            SortedSet<String> topics,
            SortedSet<String> blockedCategories,
            SortedSet<String> blockedDomains
    ) {
        accountReader.validateNotExists(loginId);

        Long publisherId = publisherRegisterPort.register(
                publisherName,
                siteUrl,
                topics,
                blockedCategories,
                blockedDomains
        );

        AccountInfo accountInfo = accountAppender.appendPublisher(loginId, password, publisherId);

        log.info("퍼블리셔 회원가입. accountId={}, publisherId={}", accountInfo.accountId(), accountInfo.publisherId());

        return AccountResponseModel.from(accountInfo);
    }

    @Transactional(readOnly = true)
    public LoginAccount login(String loginId, String password) {
        AccountInfo accountInfo = accountAuthenticator.authenticate(loginId, password);

        log.info("로그인. accountId={}, role={}", accountInfo.accountId(), accountInfo.role());

        return LoginAccount.from(accountInfo);
    }

    // 관리자 계정이 없을 때만 만든다
    @Transactional
    public void createAdminIfAbsent(String loginId, String password) {
        if (accountReader.existsAdmin()) {
            return;
        }

        AccountInfo accountInfo = accountAppender.appendAdmin(loginId, password);

        log.info("관리자 계정 생성. accountId={}", accountInfo.accountId());
    }
}
