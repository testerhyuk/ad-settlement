package io.github.hyuk.adsettlement.publisher.presentation.advice;

import io.github.hyuk.adsettlement.publisher.exception.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

@RestControllerAdvice
@Slf4j
public class PublisherExceptionHandler {
    @ExceptionHandler(DuplicateSiteUrlException.class)
    public ResponseEntity<Map<String, String>> handleDuplicateSiteUrl(
            DuplicateSiteUrlException exception
    ) {
        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(Map.of("message", exception.getMessage()));
    }

    @ExceptionHandler(PublisherIdNotFoundException.class)
    public ResponseEntity<Map<String, String>> handlePublisherIdNotFound(
            PublisherIdNotFoundException exception
    ) {
        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(Map.of("message", exception.getMessage()));
    }

    @ExceptionHandler(PublisherNotVerifiedException.class)
    public ResponseEntity<Map<String, String>> handlePublisherNotVerified(
            PublisherNotVerifiedException exception
    ) {
        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(Map.of("message", exception.getMessage()));
    }

    @ExceptionHandler(InvalidPublisherStatusException.class)
    public ResponseEntity<Map<String, String>> handleInvalidPublisherStatus(
            InvalidPublisherStatusException exception
    ) {
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(Map.of("message", exception.getMessage()));
    }

    @ExceptionHandler(InvalidPublisherTopicException.class)
    public ResponseEntity<Map<String, String>> handleInvalidPublisherTopic(
            InvalidPublisherTopicException exception
    ) {
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(Map.of("message", exception.getMessage()));
    }

    @ExceptionHandler(InvalidBlockedDomainException.class)
    public ResponseEntity<Map<String, String>> handleInvalidBlockedDomain(
            InvalidBlockedDomainException exception
    ) {
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(Map.of("message", exception.getMessage()));
    }

    @ExceptionHandler(BlockedCategoriesExceededException.class)
    public ResponseEntity<Map<String, String>> handleBlockedCategoriesExceeded(
            BlockedCategoriesExceededException exception
    ) {
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(Map.of("message", exception.getMessage()));
    }

    @ExceptionHandler(BlockedDomainsExceededException.class)
    public ResponseEntity<Map<String, String>> handleBlockedDomainsExceeded(
            BlockedDomainsExceededException exception
    ) {
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(Map.of("message", exception.getMessage()));
    }

    @ExceptionHandler(InvalidBlockedCategoryException.class)
    public ResponseEntity<Map<String, String>> handleInvalidBlockedCategory(
            InvalidBlockedCategoryException exception
    ) {
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(Map.of("message", exception.getMessage()));
    }

    @ExceptionHandler(OriginMismatchException.class)
    public ResponseEntity<Map<String, String>> handleOriginMismatch(
            OriginMismatchException exception
    ) {
        log.warn("publisher origin mismatch. {}", exception.getMessage());

        return ResponseEntity
                .status(HttpStatus.FORBIDDEN)
                .body(Map.of("message", exception.getMessage()));
    }
}
