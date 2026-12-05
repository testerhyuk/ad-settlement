package io.github.hyuk.adsettlement.adevent.presentation.advice;

import io.github.hyuk.adsettlement.adevent.exception.*;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

@RestControllerAdvice
public class AdEventExceptionHandler {
    @ExceptionHandler(AdSelectionNotFoundException.class)
    public ResponseEntity<Map<String, String>> handleAdSelectionNotFound(
            AdSelectionNotFoundException exception
    ) {
        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(Map.of("message", exception.getMessage()));
    }

    @ExceptionHandler(AdImpressionNotFoundException.class)
    public ResponseEntity<Map<String, String>> handleAdImpressionNotFound(
            AdImpressionNotFoundException exception
    ) {
        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(Map.of("message", exception.getMessage()));
    }

    @ExceptionHandler(IdempotencyKeyConflictException.class)
    public ResponseEntity<Map<String, String>> handleIdempotencyKeyConflict(
            IdempotencyKeyConflictException exception
    ) {
        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(Map.of("message", exception.getMessage()));
    }

    @ExceptionHandler(ClickIdNotFoundException.class)
    public ResponseEntity<Map<String, String>> handleClickIdNotFound(
            ClickIdNotFoundException exception
    ) {
        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(Map.of("message", exception.getMessage()));
    }

    @ExceptionHandler(InvalidConversionTimeException.class)
    public ResponseEntity<Map<String, String>> handleInvalidConversionTime(
            InvalidConversionTimeException exception
    ) {
        return ResponseEntity
                .status(HttpStatus.UNPROCESSABLE_CONTENT)
                .body(Map.of("message", exception.getMessage()));
    }

    @ExceptionHandler(ConversionPeriodExpiredException.class)
    public ResponseEntity<Map<String, String>> handleConversionPeriodExpired(
            ConversionPeriodExpiredException exception
    ) {
        return ResponseEntity
                .status(HttpStatus.UNPROCESSABLE_CONTENT)
                .body(Map.of("message", exception.getMessage()));
    }

    @ExceptionHandler(ExternalConversionIdConflictException.class)
    public ResponseEntity<Map<String, String>> handleExternalConversionIdConflict(
            ExternalConversionIdConflictException exception
    ) {
        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(Map.of("message", exception.getMessage()));
    }

    @ExceptionHandler(PurchaseConversionLimitExceededException.class)
    public ResponseEntity<Map<String, String>> handlePurchaseConversionLimitExceeded(
            ExternalConversionIdConflictException exception
    ) {
        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(Map.of("message", exception.getMessage()));
    }
}
