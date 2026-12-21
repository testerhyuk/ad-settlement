package io.github.hyuk.adsettlement.config;

import io.github.hyuk.adsettlement.account.business.model.LoginAccount;
import io.github.hyuk.adsettlement.account.exception.AccessDeniedException;
import io.github.hyuk.adsettlement.account.exception.LoginRequiredException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.HandlerMapping;

import java.util.Map;

/**
 * 로그인과 권한 확인
 * - 로그인이 필요 없는 API는 WebConfig에서 제외한다
 * - 광고나 지면처럼 DB를 조회해야 주인을 알 수 있는 것은 각 모듈의 서비스가 확인한다
 */
@Component
public class LoginCheckInterceptor implements HandlerInterceptor {
    private static final String ADVERTISER_ID = "advertiserId";
    private static final String PUBLISHER_ID = "publisherId";

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        // 1. 로그인 확인
        LoginAccount loginAccount = getLoginAccount(request);

        // 2. 역할 확인
        validateRole(request, loginAccount);

        // 3. 주소에 있는 ID가 내 ID인지 확인
        validateOwnId(request, ADVERTISER_ID, loginAccount.advertiserId(), loginAccount);
        validateOwnId(request, PUBLISHER_ID, loginAccount.publisherId(), loginAccount);

        // 4. 컨트롤러가 쓸 수 있게 내 ID를 넣어 둔다
        request.setAttribute(ADVERTISER_ID, loginAccount.advertiserId());
        request.setAttribute(PUBLISHER_ID, loginAccount.publisherId());

        return true;
    }

    private LoginAccount getLoginAccount(HttpServletRequest request) {
        HttpSession session = request.getSession(false);

        if (session == null || !(session.getAttribute(LoginAccount.SESSION_KEY) instanceof LoginAccount loginAccount)) {
            throw new LoginRequiredException("로그인이 필요합니다.");
        }

        return loginAccount;
    }

    // 규칙에 없는 주소는 막는다. 새 API를 만들고 규칙을 빠뜨려도 열려 있지 않게 하기 위해서다
    private void validateRole(HttpServletRequest request, LoginAccount loginAccount) {
        String path = String.valueOf(request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE));

        boolean allowed = switch (loginAccount.role()) {
            case "ADMIN" -> path.startsWith("/api/v1/admin/");
            case "ADVERTISER" -> path.startsWith("/api/v1/advertisers/")
                    || path.equals("/api/v1/advertisements")
                    || path.startsWith("/api/v1/advertisements/");
            case "PUBLISHER" -> path.startsWith("/api/v1/publishers/")
                    || path.startsWith("/api/v1/ad-placements/");
            default -> false;
        };

        if (!allowed) {
            throw denied(loginAccount, path);
        }
    }

    // 관리자는 모든 광고주와 퍼블리셔를 다룬다
    private void validateOwnId(HttpServletRequest request, String name, Long ownId, LoginAccount loginAccount) {
        String requestedId = getPathVariables(request).get(name);

        if (requestedId == null || loginAccount.role().equals("ADMIN")) {
            return;
        }

        if (!requestedId.equals(String.valueOf(ownId))) {
            throw denied(loginAccount, name + "=" + requestedId);
        }
    }

    @SuppressWarnings("unchecked")
    private Map<String, String> getPathVariables(HttpServletRequest request) {
        Object pathVariables = request.getAttribute(HandlerMapping.URI_TEMPLATE_VARIABLES_ATTRIBUTE);

        return pathVariables == null ? Map.of() : (Map<String, String>) pathVariables;
    }

    private AccessDeniedException denied(LoginAccount loginAccount, String target) {
        return new AccessDeniedException(
                "접근 권한이 없습니다. accountId=" + loginAccount.accountId() + ", 요청 대상: " + target
        );
    }
}
