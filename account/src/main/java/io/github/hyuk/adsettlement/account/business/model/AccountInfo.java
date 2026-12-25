package io.github.hyuk.adsettlement.account.business.model;

import java.time.Instant;

public record AccountInfo(
        Long accountId,
        String loginId,
        String role,
        Long advertiserId,
        Long publisherId,
        Instant createdAt
) {
}
