package io.github.hyuk.adsettlement.account.presentation;

import io.github.hyuk.adsettlement.account.business.AccountService;
import io.github.hyuk.adsettlement.account.business.model.AccountResponseModel;
import io.github.hyuk.adsettlement.account.business.model.LoginAccount;
import io.github.hyuk.adsettlement.account.exception.LoginRequiredException;
import io.github.hyuk.adsettlement.account.presentation.dto.AccountResponse;
import io.github.hyuk.adsettlement.account.presentation.dto.AdvertiserSignupRequest;
import io.github.hyuk.adsettlement.account.presentation.dto.LoginRequest;
import io.github.hyuk.adsettlement.account.presentation.dto.PublisherSignupRequest;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
public class AuthController {
    private final AccountService accountService;

    @PostMapping("/api/v1/auth/signup/advertisers")
    public ResponseEntity<AccountResponse> signupAdvertiser(@RequestBody @Valid AdvertiserSignupRequest request) {
        AccountResponseModel accountResponseModel = accountService.signupAdvertiser(
                request.loginId(),
                request.password(),
                request.advertiserName(),
                request.businessRegistrationNumber()
        );

        AccountResponse response = AccountResponse.from(accountResponseModel);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/api/v1/auth/signup/publishers")
    public ResponseEntity<AccountResponse> signupPublisher(@RequestBody @Valid PublisherSignupRequest request) {
        AccountResponseModel accountResponseModel = accountService.signupPublisher(
                request.loginId(),
                request.password(),
                request.publisherName(),
                request.siteUrl(),
                request.topics(),
                request.blockedCategories(),
                request.blockedDomains()
        );

        AccountResponse response = AccountResponse.from(accountResponseModel);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/api/v1/auth/login")
    public ResponseEntity<AccountResponse> login(
            @RequestBody @Valid LoginRequest request,
            HttpServletRequest httpRequest
    ) {
        LoginAccount loginAccount = accountService.login(request.loginId(), request.password());

        // 로그인 전에 쓰던 세션 ID를 그대로 쓰면, 그 ID를 미리 알아낸 사람이 로그인 상태를 가로챌 수 있다
        HttpSession session = httpRequest.getSession();
        httpRequest.changeSessionId();
        session.setAttribute(LoginAccount.SESSION_KEY, loginAccount);

        AccountResponse response = AccountResponse.from(loginAccount);

        return ResponseEntity.status(HttpStatus.OK).body(response);
    }

    // 로그인하지 않은 상태여도 성공으로 응답한다
    @PostMapping("/api/v1/auth/logout")
    public ResponseEntity<Void> logout(HttpServletRequest httpRequest) {
        HttpSession session = httpRequest.getSession(false);

        if (session != null) {
            session.invalidate();
        }

        return ResponseEntity.noContent().build();
    }

    @GetMapping("/api/v1/auth/me")
    public ResponseEntity<AccountResponse> getMe(
            @SessionAttribute(name = LoginAccount.SESSION_KEY, required = false) LoginAccount loginAccount
    ) {
        if (loginAccount == null) {
            throw new LoginRequiredException("로그인이 필요합니다.");
        }

        AccountResponse response = AccountResponse.from(loginAccount);

        return ResponseEntity.status(HttpStatus.OK).body(response);
    }
}
