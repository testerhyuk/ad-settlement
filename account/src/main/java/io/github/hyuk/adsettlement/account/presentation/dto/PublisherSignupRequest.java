package io.github.hyuk.adsettlement.account.presentation.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.SortedSet;
import java.util.TreeSet;

public record PublisherSignupRequest(
        // 영문 소문자와 숫자
        @NotNull
        @Pattern(regexp = "[a-z0-9]{4,20}", message = "아이디는 4~20자의 영문 소문자와 숫자만 쓸 수 있습니다.")
        String loginId,

        // 영문, 숫자, 특수문자. BCrypt는 72바이트까지만 받으므로 길이를 제한한다
        @NotNull
        @Pattern(regexp = "[!-~]{8,64}", message = "비밀번호는 8~64자의 영문, 숫자, 특수문자만 쓸 수 있습니다.")
        String password,

        @NotBlank
        @Size(max = 100)
        String publisherName,

        @NotBlank
        @Size(max = 255)
        String siteUrl,

        @NotEmpty
        @Size(max = 2)
        SortedSet<String> topics,

        SortedSet<String> blockedCategories,
        SortedSet<String> blockedDomains
) {
    public PublisherSignupRequest {
        blockedCategories = blockedCategories == null ? new TreeSet<>() : blockedCategories;
        blockedDomains = blockedDomains == null ? new TreeSet<>() : blockedDomains;
    }
}
