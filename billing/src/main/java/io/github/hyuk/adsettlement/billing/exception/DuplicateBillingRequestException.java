package io.github.hyuk.adsettlement.billing.exception;

public class DuplicateBillingRequestException extends RuntimeException {
    public DuplicateBillingRequestException(String message) {
        super(message);
    }
}
