package io.github.hyuk.adsettlement.billing.exception;

public class ReservationStatusUpdatedFailedException extends RuntimeException {
    public ReservationStatusUpdatedFailedException(String message) {
        super(message);
    }
}
