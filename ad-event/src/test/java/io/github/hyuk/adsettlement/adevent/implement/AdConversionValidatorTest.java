package io.github.hyuk.adsettlement.adevent.implement;

import io.github.hyuk.adsettlement.adevent.exception.AdvertiserMismatchException;
import io.github.hyuk.adsettlement.adevent.exception.InvalidConversionTimeException;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AdConversionValidatorTest {
    private final AdConversionValidator adConversionValidator = new AdConversionValidator();

    @Test
    void 광고주가_같으면_통과한다() {
        // Long 캐시 범위(127)를 넘는 값으로 확인한다
        assertDoesNotThrow(() -> adConversionValidator.validateAdvertiser(1000L, 1000L, UUID.randomUUID()));
    }

    @Test
    void 광고주가_다르면_예외가_발생한다() {
        assertThrows(
                AdvertiserMismatchException.class,
                () -> adConversionValidator.validateAdvertiser(1L, 2L, UUID.randomUUID())
        );
    }

    @Test
    void 광고주_헤더가_없으면_예외가_발생한다() {
        assertThrows(
                AdvertiserMismatchException.class,
                () -> adConversionValidator.validateAdvertiser(1L, null, UUID.randomUUID())
        );
    }

    @Test
    void 현재보다_5분_이내로_빠른_전환_시각은_통과한다() {
        Instant occurredAt = Instant.now().plus(Duration.ofMinutes(4));

        assertDoesNotThrow(() -> adConversionValidator.validateNotInFuture(occurredAt));
    }

    @Test
    void 현재보다_5분_넘게_미래인_전환_시각이면_예외가_발생한다() {
        Instant occurredAt = Instant.now().plus(Duration.ofMinutes(6));

        assertThrows(
                InvalidConversionTimeException.class,
                () -> adConversionValidator.validateNotInFuture(occurredAt)
        );
    }
}
