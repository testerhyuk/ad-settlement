package io.github.hyuk.adsettlement.bidding.presentation.advice;

import io.github.hyuk.adsettlement.bidding.exception.AdSelectionIdNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

@RestControllerAdvice
public class BiddingExceptionHandler {
    @ExceptionHandler(AdSelectionIdNotFoundException.class)
    public ResponseEntity<Map<String, String>> handleAdSelectionIdNotFound(
            AdSelectionIdNotFoundException exception
    ) {
        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(Map.of("message", exception.getMessage()));
    }
}
