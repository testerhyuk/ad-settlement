package io.github.hyuk.adsettlement.billing.presentation.advice;

import io.github.hyuk.adsettlement.billing.exception.AdvertisementNotFoundException;
import io.github.hyuk.adsettlement.billing.exception.DuplicateBillingRequestException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

@RestControllerAdvice
public class BillingControllerAdvice {
    @ExceptionHandler(AdvertisementNotFoundException.class)
    public ResponseEntity<Map<String, String>> handleAdvertisementNotFound(
            AdvertisementNotFoundException exception
    ) {
        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(Map.of("message", exception.getMessage()));
    }

    @ExceptionHandler(DuplicateBillingRequestException.class)
    public ResponseEntity<Map<String, String>> handleDuplicateBillingRequest(
            DuplicateBillingRequestException exception
    ) {
        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(Map.of("message", exception.getMessage()));
    }
}
