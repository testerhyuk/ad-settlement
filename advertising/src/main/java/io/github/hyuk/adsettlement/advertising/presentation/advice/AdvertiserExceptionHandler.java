package io.github.hyuk.adsettlement.advertising.presentation.advice;

import io.github.hyuk.adsettlement.advertising.exception.AdvertiserBlockedException;
import io.github.hyuk.adsettlement.advertising.exception.AdvertiserNotFoundException;
import io.github.hyuk.adsettlement.advertising.exception.DuplicateBusinessRegistrationNumberException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

@RestControllerAdvice
public class AdvertiserExceptionHandler {
    @ExceptionHandler(DuplicateBusinessRegistrationNumberException.class)
    public ResponseEntity<Map<String, String>> handleDuplicateBusinessRegistrationNumber(
            DuplicateBusinessRegistrationNumberException exception
    ) {
        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(Map.of("message", exception.getMessage()));
    }

    @ExceptionHandler(AdvertiserBlockedException.class)
    public ResponseEntity<Map<String, String>> handleAdvertiserBlocked(
            AdvertiserBlockedException exception
    ) {
        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(Map.of("message", exception.getMessage()));
    }

    @ExceptionHandler(AdvertiserNotFoundException.class)
    public ResponseEntity<Map<String, String>> handleAdvertiserNotFound(
            AdvertiserNotFoundException exception
    ) {
        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(Map.of("message", exception.getMessage()));
    }
}
