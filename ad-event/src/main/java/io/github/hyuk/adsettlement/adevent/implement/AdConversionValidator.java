package io.github.hyuk.adsettlement.adevent.implement;

import io.github.hyuk.adsettlement.adevent.exception.AdvertiserMismatchException;
import io.github.hyuk.adsettlement.adevent.exception.ConversionPeriodExpiredException;
import io.github.hyuk.adsettlement.adevent.exception.InvalidConversionTimeException;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

@Component
public class AdConversionValidator {
    public void validateOccurredAfterClick(Instant clickedAt, Instant occurredAt) {
        if (!occurredAt.isAfter(clickedAt)) {
            throw new InvalidConversionTimeException(
                    "전환 발생 시각은 클릭 시각보다 늦어야 합니다."
                    + " occurredAt: " + occurredAt
                    + ", clickedAt: " + clickedAt
            );
        }
    }

    public void validateWithinConversionPeriod(Instant clickedAt, Instant occurredAt) {
        // 클릭 이후 7일 이내에 전환됐는지 검증
        if (occurredAt.isAfter(clickedAt.plus(Duration.ofDays(7)))) {
            throw new ConversionPeriodExpiredException(
                    "전환 인정 기간인 7일이 초과되었습니다."
                    + " occurredAt: " + occurredAt
                    + ", clickedAt: " + clickedAt
            );
        }
    }

    public void validateAdvertiser(Long advertiserId, Long xAdvertiserId, UUID clickId) {
        if (!advertiserId.equals(xAdvertiserId)) {
            throw new AdvertiserMismatchException(
                    "광고주가 일치하지 않습니다. "
                    + "X-Advertiser-Id: " + xAdvertiserId
                    + ", clickId: " + clickId
            );
        }
    }

    public void validateNotInFuture(Instant occurredAt) {
        Instant now = Instant.now();

        if (occurredAt.isAfter(now.plus(Duration.ofMinutes(5)))) {
            throw new InvalidConversionTimeException(
                    "전환 발생 시각이 현재보다 미래입니다. "
                    + "occurredAt: " + occurredAt
                    + ", now: " + now
            );
        }
    }
}
