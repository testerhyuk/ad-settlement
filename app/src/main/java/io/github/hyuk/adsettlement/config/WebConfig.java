package io.github.hyuk.adsettlement.config;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
@RequiredArgsConstructor
public class WebConfig implements WebMvcConfigurer {
    private final LoginCheckInterceptor loginCheckInterceptor;

    // 로그인이 필요 없는 API만 제외하고 전부 확인한다
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(loginCheckInterceptor)
                .addPathPatterns("/api/v1/**")
                .excludePathPatterns(
                        // 회원가입, 로그인, 로그아웃. 내 계정 조회는 AuthController가 직접 확인한다
                        "/api/v1/auth/**",
                        // 사이트 방문자의 브라우저가 부른다
                        "/api/v1/bidding/requests",
                        "/api/v1/ad-events/impressions",
                        "/api/v1/ad-events/clicks",
                        // 광고주의 서버가 부른다
                        "/api/v1/ad-events/conversions",
                        "/api/v1/ad-events/hides"
                );
    }
}
