package io.github.hyuk.adsettlement.adevent.implement;

import io.github.hyuk.adsettlement.adevent.exception.HideReasonMismatchException;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AdHideValidatorTest {

    private final AdHideValidator adHideValidator = new AdHideValidator();

    @ParameterizedTest
    @ValueSource(strings = {"NOT_INTERESTED", "TOO_FREQUENT", "INAPPROPRIATE"})
    void 정해진_이유면_통과한다(String reason) {
        assertDoesNotThrow(() -> adHideValidator.validateReason(UUID.randomUUID(), reason));
    }

    @ParameterizedTest
    @ValueSource(strings = {"UNKNOWN", "not_interested", ""})
    void 정해진_이유가_아니면_예외가_발생한다(String reason) {
        assertThrows(
                HideReasonMismatchException.class,
                () -> adHideValidator.validateReason(UUID.randomUUID(), reason)
        );
    }
}
