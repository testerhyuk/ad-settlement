package io.github.hyuk.adsettlement.account.presentation;

import io.github.hyuk.adsettlement.account.business.AccountService;
import io.github.hyuk.adsettlement.account.business.model.AccountResponseModel;
import io.github.hyuk.adsettlement.account.business.model.LoginAccount;
import io.github.hyuk.adsettlement.account.exception.DuplicateLoginIdException;
import io.github.hyuk.adsettlement.account.exception.LoginFailedException;
import io.github.hyuk.adsettlement.account.presentation.advice.AccountExceptionHandler;
import io.github.hyuk.adsettlement.account.presentation.advice.AuthRequestExceptionHandler;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.time.Instant;
import java.util.List;
import java.util.TreeSet;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest
@Import({
        AuthController.class,
        AccountExceptionHandler.class,
        AuthRequestExceptionHandler.class
})
class AuthControllerTest {
    private static final String ADVERTISER_URL = "/api/v1/auth/signup/advertisers";
    private static final String PUBLISHER_URL = "/api/v1/auth/signup/publishers";
    private static final String PASSWORD = "password1!";
    private static final Instant CREATED_AT = Instant.parse("2026-12-21T09:00:00Z");

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AccountService accountService;

    @Test
    @DisplayName("광고주 회원가입 성공 시 201을 반환하고 비밀번호는 응답에 넣지 않는다")
    void signupAdvertiser() throws Exception {
        when(accountService.signupAdvertiser("shop01", PASSWORD, "A", "1234567890"))
                .thenReturn(new AccountResponseModel(1L, "shop01", "ADVERTISER", 7L, null, CREATED_AT));

        postJson(ADVERTISER_URL, advertiserBody("shop01", PASSWORD, "A", "1234567890"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.loginId").value("shop01"))
                .andExpect(jsonPath("$.role").value("ADVERTISER"))
                .andExpect(jsonPath("$.advertiserId").value(7))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    @DisplayName("퍼블리셔 회원가입: 차단 목록이 없으면 빈 목록으로 넘긴다")
    void signupPublisher() throws Exception {
        TreeSet<String> topics = new TreeSet<>(List.of("GAME", "SPORTS"));

        when(accountService.signupPublisher(
                "news01", PASSWORD, "뉴스", "https://test.com", topics, new TreeSet<>(), new TreeSet<>()
        )).thenReturn(new AccountResponseModel(2L, "news01", "PUBLISHER", null, 8L, CREATED_AT));

        postJson(PUBLISHER_URL, publisherBody("뉴스", "https://test.com", "[\"SPORTS\", \"GAME\"]"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("PUBLISHER"))
                .andExpect(jsonPath("$.publisherId").value(8));
    }

    @Test
    @DisplayName("아이디가 중복이면 409를 반환한다")
    void signupWithDuplicateLoginId() throws Exception {
        when(accountService.signupAdvertiser(any(), any(), any(), any()))
                .thenThrow(new DuplicateLoginIdException("이미 사용 중인 아이디입니다."));

        postJson(ADVERTISER_URL, advertiserBody("shop01", PASSWORD, "A", "1234567890"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("이미 사용 중인 아이디입니다."));
    }

    static Stream<Arguments> invalidRequests() {
        String url = "https://test.com";
        String topics = "[\"SPORTS\"]";

        return Stream.of(
                Arguments.of("아이디 3자", ADVERTISER_URL, advertiserBody("abc", PASSWORD, "A", "1234567890")),
                Arguments.of("아이디 21자", ADVERTISER_URL, advertiserBody("a".repeat(21), PASSWORD, "A", "1234567890")),
                Arguments.of("아이디에 대문자", ADVERTISER_URL, advertiserBody("Shop01", PASSWORD, "A", "1234567890")),
                Arguments.of("비밀번호 7자", ADVERTISER_URL, advertiserBody("shop01", "a".repeat(7), "A", "1234567890")),
                Arguments.of("비밀번호 65자", ADVERTISER_URL, advertiserBody("shop01", "a".repeat(65), "A", "1234567890")),
                Arguments.of("비밀번호에 한글", ADVERTISER_URL, advertiserBody("shop01", "비밀번호비밀번호", "A", "1234567890")),
                Arguments.of("필드 누락", ADVERTISER_URL, "{}"),
                Arguments.of("광고주 이름이 빈 문자열", ADVERTISER_URL, advertiserBody("shop01", PASSWORD, "", "1234567890")),
                Arguments.of("사업자등록번호 11자", ADVERTISER_URL, advertiserBody("shop01", PASSWORD, "A", "12345678901")),
                Arguments.of("퍼블리셔 이름이 공백만", PUBLISHER_URL, publisherBody("   ", url, topics)),
                Arguments.of("퍼블리셔 이름 101자", PUBLISHER_URL, publisherBody("가".repeat(101), url, topics)),
                Arguments.of("사이트 URL이 빈 문자열", PUBLISHER_URL, publisherBody("뉴스", "", topics)),
                Arguments.of("사이트 URL 256자", PUBLISHER_URL, publisherBody("뉴스", "https://" + "a".repeat(248), topics)),
                Arguments.of("주제 0개", PUBLISHER_URL, publisherBody("뉴스", url, "[]")),
                Arguments.of("주제 누락", PUBLISHER_URL, publisherBody("뉴스", url, "null")),
                Arguments.of("주제 3개", PUBLISHER_URL, publisherBody("뉴스", url, "[\"SPORTS\", \"GAME\", \"TECH\"]"))
        );
    }

    @ParameterizedTest(name = "{0}이면 400")
    @MethodSource("invalidRequests")
    @DisplayName("회원가입 요청 값이 잘못되면 400과 메시지를 반환하고 서비스를 호출하지 않는다")
    void signupInvalidRequest(String description, String url, String body) throws Exception {
        postJson(url, body)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").exists());

        verifyNoInteractions(accountService);
    }

    @Test
    @DisplayName("이름 100자, URL 255자, 아이디 20자, 비밀번호 64자는 경계값이라 가입된다")
    void signupMaxLength() throws Exception {
        when(accountService.signupAdvertiser(any(), any(), any(), any()))
                .thenReturn(new AccountResponseModel(1L, "a".repeat(20), "ADVERTISER", 7L, null, CREATED_AT));
        when(accountService.signupPublisher(any(), any(), any(), any(), any(), any(), any()))
                .thenReturn(new AccountResponseModel(2L, "news01", "PUBLISHER", null, 8L, CREATED_AT));

        postJson(ADVERTISER_URL, advertiserBody("a".repeat(20), "a".repeat(64), "가".repeat(100), "1234567890"))
                .andExpect(status().isCreated());
        postJson(PUBLISHER_URL, publisherBody("가".repeat(100), "https://" + "a".repeat(247), "[\"SPORTS\"]"))
                .andExpect(status().isCreated());
    }

    @Test
    @DisplayName("로그인하면 세션 ID를 바꾸고, 그 세션으로 내 계정을 조회한 뒤 로그아웃하면 세션이 끝난다")
    void loginAndLogout() throws Exception {
        // given
        when(accountService.login("shop01", PASSWORD))
                .thenReturn(new LoginAccount(1L, "shop01", "ADVERTISER", 7L, null));

        MockHttpSession session = new MockHttpSession();
        String oldSessionId = session.getId();

        // when & then: 로그인
        mockMvc.perform(post("/api/v1/auth/login")
                        .session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("ADVERTISER"));

        assertNotEquals(oldSessionId, session.getId());

        // when & then: 내 계정 조회
        mockMvc.perform(get("/api/v1/auth/me").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.loginId").value("shop01"))
                .andExpect(jsonPath("$.advertiserId").value(7));

        // when & then: 로그아웃
        mockMvc.perform(post("/api/v1/auth/logout").session(session))
                .andExpect(status().isNoContent());

        assertTrue(session.isInvalid());
    }

    @Test
    @DisplayName("로그인에 실패하면 401, 로그인하지 않고 내 계정을 조회하면 401을 반환한다")
    void loginFailed() throws Exception {
        when(accountService.login(any(), any()))
                .thenThrow(new LoginFailedException("아이디 또는 비밀번호가 올바르지 않습니다."));

        postJson("/api/v1/auth/login", loginBody())
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("아이디 또는 비밀번호가 올바르지 않습니다."));

        mockMvc.perform(get("/api/v1/auth/me"))
                .andExpect(status().isUnauthorized());
    }

    private ResultActions postJson(String url, String body) throws Exception {
        return mockMvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private static String loginBody() {
        return """
                { "loginId": "shop01", "password": "%s" }
                """.formatted(PASSWORD);
    }

    private static String advertiserBody(String loginId, String password, String name, String number) {
        return """
                {
                    "loginId": "%s",
                    "password": "%s",
                    "advertiserName": "%s",
                    "businessRegistrationNumber": "%s"
                }
                """.formatted(loginId, password, name, number);
    }

    private static String publisherBody(String name, String siteUrl, String topics) {
        return """
                {
                    "loginId": "news01",
                    "password": "%s",
                    "publisherName": "%s",
                    "siteUrl": "%s",
                    "topics": %s
                }
                """.formatted(PASSWORD, name, siteUrl, topics);
    }
}
