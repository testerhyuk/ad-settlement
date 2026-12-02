package io.github.hyuk.adsettlement.adevent.presentation.advice;

import io.github.hyuk.adsettlement.adevent.exception.AdImpressionNotFoundException;
import io.github.hyuk.adsettlement.adevent.exception.AdSelectionNotFoundException;
import io.github.hyuk.adsettlement.adevent.exception.IdempotencyKeyConflictException;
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
}
