package io.github.hyuk.adsettlement.publisher.exception;

public class BlockedDomainsExceededException extends RuntimeException {
    public BlockedDomainsExceededException(String message) {
        super(message);
    }
}
