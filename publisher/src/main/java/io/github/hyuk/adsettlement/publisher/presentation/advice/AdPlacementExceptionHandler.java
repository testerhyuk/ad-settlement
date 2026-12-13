package io.github.hyuk.adsettlement.publisher.presentation.advice;

import io.github.hyuk.adsettlement.publisher.exception.*;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

@RestControllerAdvice
public class AdPlacementExceptionHandler {
    @ExceptionHandler(DuplicatePublisherIdAndPlacementNameException.class)
    public ResponseEntity<Map<String, String>> handleDuplicatePublisherIdAndPlacementName(
            DuplicatePublisherIdAndPlacementNameException exception
    ) {
        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(Map.of("message", exception.getMessage()));
    }

    @ExceptionHandler(AdPlacementNotFoundException.class)
    public ResponseEntity<Map<String, String>> handleAdPlacementNotFound(
            AdPlacementNotFoundException exception
    ) {
        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(Map.of("message", exception.getMessage()));
    }

    @ExceptionHandler(AdPlacementPublisherMismatchException.class)
    public ResponseEntity<Map<String, String>> handleAdPlacementPublisherMismatch(
            AdPlacementPublisherMismatchException exception
    ) {
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(Map.of("message", exception.getMessage()));
    }

    @ExceptionHandler(InactiveAdPlacementException.class)
    public ResponseEntity<Map<String, String>> handleInactiveAdPlacement(
            InactiveAdPlacementException exception
    ) {
        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(Map.of("message", exception.getMessage()));
    }

    @ExceptionHandler(InvalidAdPlacementImageSizeException.class)
    public ResponseEntity<Map<String, String>> handleInvalidAdPlacementImageSize(
            InvalidAdPlacementImageSizeException exception
    ) {
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(Map.of("message", exception.getMessage()));
    }

    @ExceptionHandler(InvalidAdPlacementStatusException.class)
    public ResponseEntity<Map<String, String>> handleInvalidAdPlacementStatus(
            InvalidAdPlacementStatusException exception
    ) {
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(Map.of("message", exception.getMessage()));
    }
}
