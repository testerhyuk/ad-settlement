package io.github.hyuk.adsettlement.advertising.presentation.advice;

import io.github.hyuk.adsettlement.advertising.exception.AdvertisementNotBannedException;
import io.github.hyuk.adsettlement.advertising.exception.AdvertisementNotFoundException;
import io.github.hyuk.adsettlement.advertising.exception.AdvertisementNotPausedException;
import io.github.hyuk.adsettlement.advertising.exception.AdvertisementOwnerMismatchException;
import io.github.hyuk.adsettlement.advertising.exception.DuplicateAdvertisementNameException;
import io.github.hyuk.adsettlement.advertising.exception.InvalidAdvertisementCategoryException;
import io.github.hyuk.adsettlement.advertising.exception.InvalidAdvertisementStatusException;
import io.github.hyuk.adsettlement.advertising.exception.InvalidAdvertisementTopicException;
import io.github.hyuk.adsettlement.advertising.exception.InvalidAdvertisementTypeException;
import io.github.hyuk.adsettlement.advertising.exception.InvalidAverageDailyBudgetException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

@Slf4j
@RestControllerAdvice
public class AdvertisementExceptionHandler {
    @ExceptionHandler(DuplicateAdvertisementNameException.class)
    public ResponseEntity<Map<String, String>> handleDuplicateAdvertisementName(
            DuplicateAdvertisementNameException exception
    ) {
        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(Map.of("message", exception.getMessage()));
    }

    @ExceptionHandler(InvalidAdvertisementStatusException.class)
    public ResponseEntity<Map<String, String>> handleInvalidAdvertisementStatus(
            InvalidAdvertisementStatusException exception
    ) {
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(Map.of("message", exception.getMessage()));
    }

    @ExceptionHandler(InvalidAdvertisementTypeException.class)
    public ResponseEntity<Map<String, String>> handleInvalidAdvertisementType(
            InvalidAdvertisementTypeException exception
    ) {
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(Map.of("message", exception.getMessage()));
    }

    @ExceptionHandler(InvalidAdvertisementCategoryException.class)
    public ResponseEntity<Map<String, String>> handleInvalidAdvertisementCategory(
            InvalidAdvertisementCategoryException exception
    ) {
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(Map.of("message", exception.getMessage()));
    }

    @ExceptionHandler(InvalidAdvertisementTopicException.class)
    public ResponseEntity<Map<String, String>> handleInvalidAdvertisementTopic(
            InvalidAdvertisementTopicException exception
    ) {
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(Map.of("message", exception.getMessage()));
    }

    @ExceptionHandler(InvalidAverageDailyBudgetException.class)
    public ResponseEntity<Map<String, String>> handleInvalidAverageDailyBudget(
            InvalidAverageDailyBudgetException exception
    ) {
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(Map.of("message", exception.getMessage()));
    }

    @ExceptionHandler(AdvertisementNotBannedException.class)
    public ResponseEntity<Map<String, String>> handleAdvertisementNotBanned(
            AdvertisementNotBannedException exception
    ) {
        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(Map.of("message", exception.getMessage()));
    }

    @ExceptionHandler(AdvertisementNotPausedException.class)
    public ResponseEntity<Map<String, String>> handleAdvertisementNotPaused(
            AdvertisementNotPausedException exception
    ) {
        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(Map.of("message", exception.getMessage()));
    }

    @ExceptionHandler(AdvertisementOwnerMismatchException.class)
    public ResponseEntity<Map<String, String>> handleAdvertisementOwnerMismatch(
            AdvertisementOwnerMismatchException exception
    ) {
        log.warn("광고 소유 광고주 불일치. {}", exception.getMessage());

        return ResponseEntity
                .status(HttpStatus.FORBIDDEN)
                .body(Map.of("message", exception.getMessage()));
    }

    @ExceptionHandler(AdvertisementNotFoundException.class)
    public ResponseEntity<Map<String, String>> handleAdvertisementNotFound(
            AdvertisementNotFoundException exception
    ) {
        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(Map.of("message", exception.getMessage()));
    }
}
