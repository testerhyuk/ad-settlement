package io.github.hyuk.adsettlement.account.business;

import io.github.hyuk.adsettlement.account.business.properties.AdminAccountProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * 서버가 켜질 때 관리자 계정을 만든다
 * - 관리자는 회원가입으로 만들 수 없다
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AdminAccountInitializer implements ApplicationRunner {
    private final AccountService accountService;
    private final AdminAccountProperties adminAccountProperties;

    @Override
    public void run(ApplicationArguments args) {
        if (adminAccountProperties.isEmpty()) {
            log.warn("관리자 계정 설정이 비어 있어 만들지 않음. ADMIN_LOGIN_ID와 ADMIN_PASSWORD를 확인하세요.");
            return;
        }

        accountService.createAdminIfAbsent(adminAccountProperties.loginId(), adminAccountProperties.password());
    }
}
