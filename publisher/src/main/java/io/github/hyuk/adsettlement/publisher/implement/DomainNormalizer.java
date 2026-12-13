package io.github.hyuk.adsettlement.publisher.implement;

import io.github.hyuk.adsettlement.publisher.exception.InvalidBlockedDomainException;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.*;
import java.util.regex.Pattern;

@Component
public class DomainNormalizer {
    private static final String DEFAULT_SCHEME = "https://";
    private static final String WWW_PREFIX = "www.";

    // 점으로 나뉜 라벨이 2개 이상, 라벨은 영문 소문자·숫자·하이픈(앞뒤 하이픈 불가), 전체 253자 이하
    private static final Pattern DOMAIN_PATTERN = Pattern.compile(
            "^(?=.{1,253}$)([a-z0-9]([a-z0-9-]{0,61}[a-z0-9])?\\.)+[a-z0-9]([a-z0-9-]{0,61}[a-z0-9])?$"
    );

    /**
     * 차단 도메인 목록을 정규화한다.
     * 중복은 Set이 제거하고, 정렬된 Set이라 응답 순서가 일정하다.
     */
    public SortedSet<String> normalizeBlockedDomains(Collection<String> inputs) {
        SortedSet<String> domains = new TreeSet<>();

        for (String input : inputs) {
            domains.add(normalizeBlockedDomain(input));
        }

        return domains;
    }

    /**
     * 차단 도메인 하나를 정규화한다.
     * 예: "https://www.Competitor.com/sale?x=1" → "competitor.com"
     */
    public String normalizeBlockedDomain(String input) {
        String host = extractHost(input)
                .orElseThrow(() -> new InvalidBlockedDomainException("도메인으로 읽을 수 없는 값입니다."));

        String domain = host.startsWith(WWW_PREFIX) ? host.substring(WWW_PREFIX.length()) : host;

        if (!DOMAIN_PATTERN.matcher(domain).matches()) {
            throw new InvalidBlockedDomainException("도메인으로 읽을 수 없는 값입니다.");
        }

        return domain;
    }

    /**
     * URL이나 도메인에서 호스트만 뽑아 소문자로 돌려준다.
     * 경로, 쿼리, 포트, 사용자 정보는 버린다. www.는 떼지 않는다.
     * 읽을 수 없으면 빈 값을 돌려준다. 어떤 예외로 바꿀지는 부르는 쪽이 정한다.
     */
    public Optional<String> extractHost(String input) {
        if (input == null || input.isBlank()) {
            return Optional.empty();
        }

        String trimmed = input.trim();

        // "competitor.com"처럼 스킴 없이 오면 붙여서 URL로 읽는다
        String url = trimmed.contains("://") ? trimmed : DEFAULT_SCHEME + trimmed;

        try {
            String host = new URI(url).getHost();

            if (host == null || host.isBlank()) {
                return Optional.empty();
            }

            return Optional.of(host.toLowerCase(Locale.ROOT));
        } catch (URISyntaxException exception) {
            return Optional.empty();
        }
    }
}
