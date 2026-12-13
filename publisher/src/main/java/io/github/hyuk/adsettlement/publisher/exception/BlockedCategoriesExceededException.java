package io.github.hyuk.adsettlement.publisher.exception;

public class BlockedCategoriesExceededException extends RuntimeException {
    public BlockedCategoriesExceededException(String message) {
        super(message);
    }
}
