package io.github.hyuk.adsettlement.config;

import io.github.hyuk.adsettlement.account.business.AccountService;
import io.github.hyuk.adsettlement.account.business.model.LoginAccount;
import io.github.hyuk.adsettlement.adevent.business.AdClickService;
import io.github.hyuk.adsettlement.adevent.business.AdConversionService;
import io.github.hyuk.adsettlement.adevent.business.AdHideService;
import io.github.hyuk.adsettlement.adevent.business.AdImpressionService;
import io.github.hyuk.adsettlement.advertising.business.AdvertisementService;
import io.github.hyuk.adsettlement.advertising.business.AdvertiserService;
import io.github.hyuk.adsettlement.advertising.business.CreativeService;
import io.github.hyuk.adsettlement.advertising.exception.DuplicateBusinessRegistrationNumberException;
import io.github.hyuk.adsettlement.bidding.business.BiddingService;
import io.github.hyuk.adsettlement.publisher.business.AdPlacementService;
import io.github.hyuk.adsettlement.publisher.business.PublisherService;
import io.github.hyuk.adsettlement.publisher.exception.DuplicateSiteUrlException;
import io.github.hyuk.adsettlement.publisher.exception.OriginMismatchException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** 모든 모듈의 컨트롤러와 실제 인터셉터 설정을 함께 띄워 확인한다 */
@WebMvcTest
class LoginCheckInterceptorTest {
    private static final LoginAccount ADVERTISER = new LoginAccount(1L, "shop01", "ADVERTISER", 7L, null);
    private static final LoginAccount PUBLISHER = new LoginAccount(2L, "news01", "PUBLISHER", null, 8L);
    private static final LoginAccount ADMIN = new LoginAccount(3L, "admin", "ADMIN", null, null);

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AccountService accountService;

    @MockitoBean
    private AdvertisementService advertisementService;

    @MockitoBean
    private AdvertiserService advertiserService;

    @MockitoBean
    private CreativeService creativeService;

    @MockitoBean
    private AdPlacementService adPlacementService;

    @MockitoBean
    private PublisherService publisherService;

    @MockitoBean
    private BiddingService biddingService;

    @MockitoBean
    private AdImpressionService adImpressionService;

    @MockitoBean
    private AdClickService adClickService;

    @MockitoBean
    private AdConversionService adConversionService;

    @MockitoBean
    private AdHideService adHideService;

    @ParameterizedTest(name = "{0} {1}")
    @CsvSource({
            "GET, /api/v1/advertisers/7",
            "GET, /api/v1/advertisers/7/advertisements",
            "POST, /api/v1/advertisements",
            "GET, /api/v1/advertisements/10",
            "POST, /api/v1/advertisements/10/resume",
            "POST, /api/v1/advertisements/10/creatives",
            "GET, /api/v1/publishers/8",
            "GET, /api/v1/publishers/8/ad-placements",
            "POST, /api/v1/publishers/8/ad-placements",
            "GET, /api/v1/ad-placements/101",
            "POST, /api/v1/admin/advertisements/10/ban",
            "POST, /api/v1/admin/advertisements/10/unban",
            "POST, /api/v1/admin/advertisers/7/block",
            "POST, /api/v1/admin/advertisers/7/unblock",
            "PATCH, /api/v1/admin/ad-placements/101/status",
            "PATCH, /api/v1/admin/publishers/8/status",
            "PUT, /api/v1/admin/publishers/8/topics",
            "PUT, /api/v1/admin/publishers/8/blocked-categories",
            "PUT, /api/v1/admin/publishers/8/blocked-domains"
    })
    @DisplayName("로그인하지 않으면 401을 반환한다")
    void withoutLogin(String method, String url) throws Exception {
        mockMvc.perform(request(HttpMethod.valueOf(method), url))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("로그인이 필요합니다."));
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {
            "/api/v1/ad-events/impressions",
            "/api/v1/ad-events/clicks",
            "/api/v1/ad-events/conversions",
            "/api/v1/ad-events/hides",
            "/api/v1/auth/login",
            "/api/v1/auth/signup/advertisers",
            "/api/v1/auth/signup/publishers"
    })
    @DisplayName("로그인이 필요 없는 API는 막지 않는다: 본문을 비워 보내면 401이 아니라 400이 나온다")
    void publicApis(String url) throws Exception {
        mockMvc.perform(post(url).contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("광고 요청은 로그인 없이 부를 수 있다: 파라미터 없이 보내면 401이 아니라 400이 나온다")
    void biddingIsPublic() throws Exception {
        mockMvc.perform(get("/api/v1/bidding/requests"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("광고 요청의 출처가 다르면 403을 반환하고 출처 허용 헤더를 붙이지 않는다")
    void biddingOriginMismatch() throws Exception {
        when(biddingService.requestAdvertisements(any(), any(), any(), any()))
                .thenThrow(new OriginMismatchException("등록된 사이트의 요청이 아닙니다."));

        mockMvc.perform(get("/api/v1/bidding/requests")
                        .param("publisherId", "8")
                        .param("placementId", "101")
                        .header("Origin", "https://copy.com"))
                .andExpect(status().isForbidden())
                .andExpect(header().doesNotExist("Access-Control-Allow-Origin"));
    }

    @Test
    @DisplayName("역할이 다르면 403을 반환하고 서비스를 호출하지 않는다")
    void wrongRole() throws Exception {
        mockMvc.perform(as(ADVERTISER, post("/api/v1/admin/advertisements/10/ban")))
                .andExpect(status().isForbidden());
        mockMvc.perform(as(ADVERTISER, get("/api/v1/ad-placements/101")))
                .andExpect(status().isForbidden());
        mockMvc.perform(as(PUBLISHER, get("/api/v1/advertisements/10")))
                .andExpect(status().isForbidden());
        mockMvc.perform(as(PUBLISHER, post("/api/v1/admin/advertisers/7/block")))
                .andExpect(status().isForbidden());
        mockMvc.perform(as(ADMIN, get("/api/v1/advertisements/10")))
                .andExpect(status().isForbidden());

        verifyNoInteractions(advertisementService, advertiserService, adPlacementService);
    }

    @Test
    @DisplayName("주소의 ID가 내 ID가 아니면 403을 반환하고 서비스를 호출하지 않는다")
    void otherId() throws Exception {
        mockMvc.perform(as(ADVERTISER, get("/api/v1/advertisers/9")))
                .andExpect(status().isForbidden());
        mockMvc.perform(as(PUBLISHER, post("/api/v1/publishers/9/ad-placements")))
                .andExpect(status().isForbidden());

        verifyNoInteractions(advertiserService, adPlacementService);
    }

    @Test
    @DisplayName("규칙에 없는 주소는 로그인해도 403을 반환한다")
    void unknownPath() throws Exception {
        mockMvc.perform(as(ADMIN, get("/api/v1/something-new")))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("로그인한 광고주의 ID를 서비스에 넘긴다")
    void passOwnId() throws Exception {
        mockMvc.perform(as(ADVERTISER, post("/api/v1/advertisements/10/resume")))
                .andExpect(status().isNoContent());

        verify(advertisementService).resumeAdvertisement(10L, 7L);
    }

    @Test
    @DisplayName("관리자는 모든 광고주를 차단할 수 있다")
    void admin() throws Exception {
        mockMvc.perform(as(ADMIN, post("/api/v1/admin/advertisers/7/block")))
                .andExpect(status().isNoContent());

        verify(advertiserService).blockAdvertiser(7L);
    }

    @Test
    @DisplayName("회원가입 중 사업자등록번호나 사이트 URL이 중복이면 409를 반환한다")
    void signupDuplicate() throws Exception {
        when(accountService.signupAdvertiser(any(), any(), any(), any()))
                .thenThrow(new DuplicateBusinessRegistrationNumberException("이미 등록된 사업자등록번호입니다."));
        when(accountService.signupPublisher(any(), any(), any(), any(), any(), any(), any()))
                .thenThrow(new DuplicateSiteUrlException("이미 등록된 퍼블리셔입니다."));

        mockMvc.perform(post("/api/v1/auth/signup/advertisers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "loginId": "shop01",
                                    "password": "password1!",
                                    "advertiserName": "A",
                                    "businessRegistrationNumber": "1234567890"
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("이미 등록된 사업자등록번호입니다."));
        mockMvc.perform(post("/api/v1/auth/signup/publishers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "loginId": "news01",
                                    "password": "password1!",
                                    "publisherName": "뉴스",
                                    "siteUrl": "https://test.com",
                                    "topics": ["SPORTS"]
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("이미 등록된 퍼블리셔입니다."));
    }

    private MockHttpServletRequestBuilder as(LoginAccount loginAccount, MockHttpServletRequestBuilder request) {
        return request.sessionAttr(LoginAccount.SESSION_KEY, loginAccount);
    }
}
